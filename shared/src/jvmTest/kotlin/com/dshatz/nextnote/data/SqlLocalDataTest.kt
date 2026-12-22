package com.dshatz.nextnote.data

import com.dshatz.nextcloud.Credentials
import com.dshatz.nextcloud.ServerUrl
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class SqlLocalDataTest {
    private val database = inMemoryDatabase()
    private val localData = SqlLocalData(database)
    private val repository = LocalNotesRepository(database, FakeClock())
    private val alice = Credentials(ServerUrl.parse("https://cloud.example.com"), "alice", "pw1")

    private fun noteCount() = database.noteQueries.selectVisible().executeAsList().size

    @Test
    fun sameAccountKeepsNotesEvenWithANewAppPassword() = runBlocking<Unit> {
        localData.bindAccount(alice)
        repository.save("a", "Title", "Body", false)

        localData.bindAccount(alice.copy(appPassword = "rotated"))

        assertEquals(1, noteCount())
    }

    @Test
    fun differentAccountWipesNotesAndSyncState() = runBlocking<Unit> {
        localData.bindAccount(alice)
        repository.save("a", "Title", "Body", false)
        database.syncMetaQueries.upsert("pruneBefore", "123")

        localData.bindAccount(alice.copy(loginName = "bob"))

        assertEquals(0, noteCount())
        assertEquals(null, database.syncMetaQueries.selectValue("pruneBefore").executeAsOneOrNull())
    }

    @Test
    fun differentServerWipesNotes() = runBlocking<Unit> {
        localData.bindAccount(alice)
        repository.save("a", "Title", "Body", false)

        localData.bindAccount(alice.copy(server = ServerUrl.parse("https://other.example.com")))

        assertEquals(0, noteCount())
    }

    @Test
    fun wipeRemovesEverything() = runBlocking<Unit> {
        localData.bindAccount(alice)
        repository.save("a", "Title", "Body", false)

        localData.wipe()

        assertEquals(0, noteCount())
    }
}
