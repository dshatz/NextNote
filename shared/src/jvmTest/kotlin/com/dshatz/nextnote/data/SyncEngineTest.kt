package com.dshatz.nextnote.data

import com.dshatz.nextcloud.http.NextcloudException
import com.dshatz.nextcloud.notes.NoteDraft
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SyncEngineTest {
    private val database = inMemoryDatabase()
    private val clock = FakeClock()
    private val repository = LocalNotesRepository(database, clock)
    private val server = FakeServer()
    private val engine = DefaultSyncEngine(database, server)

    private fun rows() = database.noteQueries.selectVisible().executeAsList()

    private fun row(localId: String) = database.noteQueries.selectByLocalId(localId).executeAsOne()

    private suspend fun pullOnce(): String {
        val note = server.add(title = "Remote", content = "remote body")
        engine.sync()
        return rows().single { it.remote_id == note.id }.local_id
    }

    @Test
    fun noteCreatedOfflineIsPushedAndAdoptsServerIdentity() = runBlocking<Unit> {
        repository.save("a", "Title", "Body", favorite = true)

        engine.sync()

        assertEquals(listOf(NoteDraft(title = "Title", content = "Body", favorite = true)), server.created)
        val row = row("a")
        assertNotNull(row.remote_id)
        assertEquals(server.notes.getValue(row.remote_id!!).etag, row.etag)
        assertEquals(0L, row.dirty_fields)
        assertFalse(repository.get("a")!!.pending)
    }

    @Test
    fun noteCreatedInAFolderIsPushedWithItsCategory() = runBlocking<Unit> {
        repository.save("a", "Title", "Body", favorite = false, category = "work/projects")

        engine.sync()

        assertEquals("work/projects", server.created.single().category)
        assertEquals("work/projects", repository.get("a")!!.category)
    }

    @Test
    fun pulledNotesKeepTheirCategory() = runBlocking<Unit> {
        val note = server.add(title = "Remote", category = "recipes")

        engine.sync()

        assertEquals("recipes", rows().single { it.remote_id == note.id }.category)
    }

    @Test
    fun serverSanitizedTitleReplacesTheLocalOne() = runBlocking<Unit> {
        repository.save("a", "Title", "Body", favorite = false)
        server.rejectCreates = null

        engine.sync()
        val remoteId = row("a").remote_id!!
        server.notes[remoteId] = server.notes.getValue(remoteId).copy(title = "Title (1)")

        assertEquals("Title", row("a").title)
    }

    @Test
    fun editPushesOnlyTheChangedFields() = runBlocking<Unit> {
        val localId = pullOnce()

        repository.setFavorite(localId, true)
        engine.sync()

        assertEquals(NoteDraft(favorite = true), server.updates.single().second)
        assertEquals("remote body", server.notes.values.single().content)
        assertTrue(server.notes.values.single().favorite)
        assertFalse(repository.get(localId)!!.pending)
    }

    @Test
    fun staleEtagRebasesLocalEditsOntoTheServerVersion() = runBlocking<Unit> {
        val localId = pullOnce()
        val remoteId = row(localId).remote_id!!

        server.editExternally(remoteId, content = "edited on another device")
        repository.setFavorite(localId, true)
        engine.sync()

        val serverNote = server.notes.getValue(remoteId)
        assertEquals("edited on another device", serverNote.content)
        assertTrue(serverNote.favorite)
        assertEquals("edited on another device", repository.get(localId)!!.content)
        assertTrue(repository.get(localId)!!.favorite)
    }

    @Test
    fun deleteIsPushedAndTombstoneRemoved() = runBlocking<Unit> {
        val localId = pullOnce()
        val remoteId = row(localId).remote_id!!

        repository.delete(localId)
        engine.sync()

        assertEquals(listOf(remoteId), server.deleted)
        assertTrue(database.noteQueries.selectByLocalId(localId).executeAsList().isEmpty())
    }

    @Test
    fun deletingAnAlreadyDeletedNoteSucceeds() = runBlocking<Unit> {
        val localId = pullOnce()
        server.removeExternally(row(localId).remote_id!!)

        repository.delete(localId)
        engine.sync()

        assertTrue(database.noteQueries.selectByLocalId(localId).executeAsList().isEmpty())
    }

    @Test
    fun noteNeverPushedIsDroppedLocallyOnDelete() = runBlocking<Unit> {
        repository.save("a", "Title", "Body", false)

        repository.delete("a")
        engine.sync()

        assertTrue(server.created.isEmpty())
        assertTrue(database.noteQueries.selectByLocalId("a").executeAsList().isEmpty())
    }

    @Test
    fun pullInsertsNewRemoteNotes() = runBlocking<Unit> {
        server.add(title = "One")
        server.add(title = "Two")

        engine.sync()

        assertEquals(setOf("One", "Two"), rows().map { it.title }.toSet())
    }

    @Test
    fun pullUpdatesCleanNotesAndRemovesDeletedOnes() = runBlocking<Unit> {
        val kept = server.add(title = "Kept")
        val gone = server.add(title = "Gone")
        engine.sync()

        server.editExternally(kept.id, content = "new body")
        server.removeExternally(gone.id)
        engine.sync()

        assertEquals(listOf("Kept"), rows().map { it.title })
        assertEquals("new body", rows().single().content)
    }

    @Test
    fun pullNeverOverwritesLocalEdits() = runBlocking<Unit> {
        val localId = pullOnce()
        val remoteId = row(localId).remote_id!!

        repository.save(localId, "Remote", "local edit", favorite = false)
        server.editExternally(remoteId, content = "remote edit")
        server.offline = false
        engine.sync()

        assertEquals("local edit", server.notes.getValue(remoteId).content)
    }

    @Test
    fun noteDeletedOnServerWhileEditedLocallyIsRecreated() = runBlocking<Unit> {
        val localId = pullOnce()
        server.removeExternally(row(localId).remote_id!!)

        repository.save(localId, "Remote", "still mine", favorite = false)
        engine.sync()

        assertEquals("still mine", server.notes.values.single().content)
        assertEquals(server.notes.keys.single(), row(localId).remote_id)
    }

    @Test
    fun editMadeWhilePushingStaysPending() = runBlocking<Unit> {
        val localId = pullOnce()
        repository.save(localId, "Remote", "first edit", favorite = false)
        server.beforeUpdate = {
            server.beforeUpdate = null
            repository.save(localId, "Remote", "second edit", favorite = false)
        }

        engine.sync()

        assertEquals("first edit", server.notes.values.single().content)
        assertEquals("second edit", repository.get(localId)!!.content)
        assertTrue(repository.get(localId)!!.pending)

        engine.sync()

        assertEquals("second edit", server.notes.values.single().content)
        assertFalse(repository.get(localId)!!.pending)
    }

    @Test
    fun offlineFailureKeepsChangesPendingAndThrows() = runBlocking<Unit> {
        repository.save("a", "Title", "Body", false)
        server.offline = true

        assertFailsWith<RuntimeException> { engine.sync() }

        assertTrue(repository.get("a")!!.pending)
        assertNull(row("a").remote_id)

        server.offline = false
        engine.sync()

        assertNotNull(row("a").remote_id)
    }

    @Test
    fun rejectedNoteIsParkedWithAnErrorUntilEditedAgain() = runBlocking<Unit> {
        repository.save("a", "Bad", "Body", false)
        server.rejectCreates = NextcloudException.BadRequest()

        engine.sync()

        assertNotNull(row("a").sync_error)
        assertTrue(database.noteQueries.selectPending().executeAsList().isEmpty())

        server.rejectCreates = null
        repository.save("a", "Better", "Body", false)

        assertNull(row("a").sync_error)
        assertEquals(1, database.noteQueries.selectPending().executeAsList().size)
    }

    @Test
    fun pullTokenFromTheServerIsUsedNextTime() = runBlocking<Unit> {
        engine.sync()
        engine.sync()

        assertEquals(listOf(null, 101L), server.tokensSeen)
    }

    @Test
    fun readOnlyFlagAndMetadataAreStoredFromTheServer() = runBlocking<Unit> {
        server.add(title = "Shared", favorite = true)

        engine.sync()

        val row = rows().single()
        assertTrue(row.favorite)
        assertEquals(0L, row.dirty_fields)
        assertNotNull(row.etag)
    }
}
