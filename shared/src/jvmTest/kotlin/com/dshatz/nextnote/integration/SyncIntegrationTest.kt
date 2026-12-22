package com.dshatz.nextnote.integration

import com.dshatz.nextcloud.NextcloudClient
import com.dshatz.nextcloud.notes.NoteDraft
import com.dshatz.nextnote.data.DefaultSyncEngine
import com.dshatz.nextnote.data.FakeClock
import com.dshatz.nextnote.data.LocalNotesRepository
import com.dshatz.nextnote.data.inMemoryDatabase
import com.dshatz.nextnote.testing.DockerNextcloud
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SyncIntegrationTest {
    private val credentials = DockerNextcloud.shared.credentials()
    private val thisDevice = NextcloudClient.create(credentials)
    private val otherDevice = NextcloudClient.create(credentials)
    private val database = inMemoryDatabase()
    private val repository = LocalNotesRepository(database, FakeClock())
    private val engine = DefaultSyncEngine(database, thisDevice.notes)

    private fun localNotes() = database.noteQueries.selectVisible().executeAsList()

    @AfterTest
    fun tearDown() = runBlocking {
        otherDevice.notes.list().forEach { otherDevice.notes.delete(it.id) }
        thisDevice.close()
        otherDevice.close()
    }

    @Test
    fun noteWrittenOfflineReachesTheServer() = runBlocking<Unit> {
        repository.save("a", "Shopping", "milk", favorite = true)

        engine.sync()

        val remote = otherDevice.notes.list().single()
        assertEquals("Shopping", remote.title)
        assertEquals("milk", remote.content)
        assertTrue(remote.favorite)
        assertFalse(repository.get("a")!!.pending)
    }

    @Test
    fun titleSanitizedByTheServerIsAdopted() = runBlocking<Unit> {
        repository.save("a", "a/b:c?", "body", favorite = false)

        engine.sync()

        val remote = otherDevice.notes.list().single()
        assertEquals(remote.title, repository.get("a")!!.title)
    }

    @Test
    fun changesMadeOnAnotherDeviceArrive() = runBlocking<Unit> {
        val created = otherDevice.notes.create(NoteDraft(title = "Remote", content = "v1"))
        engine.sync()
        assertEquals(listOf("v1"), localNotes().map { it.content })

        otherDevice.notes.update(created, NoteDraft(content = "v2", favorite = true))
        engine.sync()
        assertEquals(listOf("v2"), localNotes().map { it.content })
        assertTrue(localNotes().single().favorite)

        otherDevice.notes.delete(created.id)
        engine.sync()
        assertTrue(localNotes().isEmpty())
    }

    @Test
    fun repeatedSyncsKeepNotesThatTheServerReportsAsUnchanged() = runBlocking<Unit> {
        otherDevice.notes.create(NoteDraft(title = "Stable", content = "body"))
        engine.sync()

        engine.sync()
        engine.sync()

        assertEquals(listOf("Stable"), localNotes().map { it.title })
    }

    @Test
    fun favoriteToggleKeepsEditsMadeElsewhere() = runBlocking<Unit> {
        val created = otherDevice.notes.create(NoteDraft(title = "Shared", content = "v1"))
        engine.sync()
        val localId = localNotes().single().local_id

        otherDevice.notes.update(created, NoteDraft(content = "edited elsewhere"))
        repository.setFavorite(localId, true)
        engine.sync()

        val remote = otherDevice.notes.list().single()
        assertEquals("edited elsewhere", remote.content)
        assertTrue(remote.favorite)
        assertEquals("edited elsewhere", repository.get(localId)!!.content)
        assertFalse(repository.get(localId)!!.pending)
    }

    @Test
    fun localEditToANoteDeletedElsewhereRecreatesIt() = runBlocking<Unit> {
        val created = otherDevice.notes.create(NoteDraft(title = "Doomed", content = "v1"))
        engine.sync()
        val localId = localNotes().single().local_id
        otherDevice.notes.delete(created.id)

        repository.save(localId, "Doomed", "still mine", favorite = false)
        engine.sync()

        assertEquals("still mine", otherDevice.notes.list().single().content)
    }

    @Test
    fun noteRestoredFromTrashComesBack() = runBlocking<Unit> {
        val created = otherDevice.notes.create(NoteDraft(title = "Phoenix", content = "ashes"))
        engine.sync()
        otherDevice.notes.delete(created.id)
        engine.sync()
        assertTrue(localNotes().isEmpty())
        delay(1_500)

        otherDevice.trash.restore(otherDevice.notes.trashed().first { it.title == "Phoenix" }.item)
        engine.sync()

        assertEquals(listOf("ashes"), localNotes().map { it.content })
    }

    @Test
    fun localDeleteRemovesTheNoteFromTheServer() = runBlocking<Unit> {
        repository.save("a", "Temp", "body", favorite = false)
        engine.sync()
        assertNotNull(otherDevice.notes.list().singleOrNull())

        repository.delete("a")
        engine.sync()

        assertTrue(otherDevice.notes.list().isEmpty())
        assertTrue(localNotes().isEmpty())
    }
}
