package com.dshatz.nextnote.data

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LocalNotesRepositoryTest {
    private val database = inMemoryDatabase()
    private val clock = FakeClock()
    private val repository = LocalNotesRepository(database, clock)

    private suspend fun all() = repository.observeAll().first()

    @Test
    fun savedNoteIsStoredAsPending() = runBlocking<Unit> {
        repository.save("a", "Title", "Body", favorite = false)

        val note = repository.get("a")!!

        assertEquals("Title", note.title)
        assertEquals("Body", note.content)
        assertTrue(note.pending)
    }

    @Test
    fun savingChangesMarksOnlyChangedFieldsDirty() = runBlocking<Unit> {
        repository.save("a", "Title", "Body", favorite = false)
        database.noteQueries.applyPushed(7, "etag", 1, "Title", 1, "a")

        repository.save("a", "Title", "Body changed", favorite = false)

        assertEquals(DirtyFields.CONTENT, database.noteQueries.selectByLocalId("a").executeAsOne().dirty_fields)
    }

    @Test
    fun savingIdenticalValuesIsANoOp() = runBlocking<Unit> {
        repository.save("a", "Title", "Body", favorite = false)
        database.noteQueries.applyPushed(7, "etag", 1, "Title", 1, "a")

        repository.save("a", "Title", "Body", favorite = false)

        assertFalse(repository.get("a")!!.pending)
    }

    @Test
    fun setFavoriteMarksOnlyFavoriteDirty() = runBlocking<Unit> {
        repository.save("a", "Title", "Body", favorite = false)
        database.noteQueries.applyPushed(7, "etag", 1, "Title", 1, "a")

        repository.setFavorite("a", true)

        val row = database.noteQueries.selectByLocalId("a").executeAsOne()
        assertEquals(DirtyFields.FAVORITE, row.dirty_fields)
        assertTrue(row.favorite)
    }

    @Test
    fun deletedNoteDisappearsButStaysAsTombstone() = runBlocking<Unit> {
        repository.save("a", "Title", "Body", favorite = false)

        repository.delete("a")

        assertNull(repository.get("a"))
        assertTrue(all().isEmpty())
        assertTrue(database.noteQueries.selectByLocalId("a").executeAsOne().deleted)
    }

    @Test
    fun editsOfDeletedNotesAreIgnored() = runBlocking<Unit> {
        repository.save("a", "Title", "Body", favorite = false)
        repository.delete("a")

        repository.save("a", "Title", "Resurrected", favorite = false)

        assertNull(repository.get("a"))
    }

    @Test
    fun favoritesComeFirstThenNewest() = runBlocking<Unit> {
        clock.seconds = 10
        repository.save("old", "Old", "", false)
        clock.seconds = 20
        repository.save("new", "New", "", false)
        clock.seconds = 5
        repository.save("fav", "Fav", "", true)

        assertEquals(listOf("fav", "new", "old"), all().map { it.localId })
    }

    @Test
    fun observeAllEmitsOnEveryChange() = runBlocking<Unit> {
        val emissions = Channel<List<LocalNote>>(Channel.UNLIMITED)
        val collector = launch { repository.observeAll().collect { emissions.send(it) } }
        assertTrue(withTimeout(5_000) { emissions.receive() }.isEmpty())

        repository.save("a", "Title", "Body", false)

        assertEquals(listOf("a"), withTimeout(5_000) { emissions.receive() }.map { it.localId })
        collector.cancel()
    }
}
