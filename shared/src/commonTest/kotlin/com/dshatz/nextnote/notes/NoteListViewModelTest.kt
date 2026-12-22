package com.dshatz.nextnote.notes

import com.dshatz.nextnote.FakeNetworkMonitor
import com.dshatz.nextnote.FakeNotesRepository
import com.dshatz.nextnote.FakeSyncEngine
import com.dshatz.nextnote.data.SyncCoordinator
import com.dshatz.nextnote.loggedInSession
import com.dshatz.nextnote.localNote
import com.dshatz.nextnote.notes.list.FolderItem
import com.dshatz.nextnote.notes.list.NoteFilter
import com.dshatz.nextnote.notes.list.NoteListViewModel
import com.dshatz.nextnote.notes.list.folderTree
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class NoteListViewModelTest {
    private val repository = FakeNotesRepository(listOf(localNote("a"), localNote("b")))

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private suspend fun viewModel(): NoteListViewModel {
        val session = loggedInSession()
        return NoteListViewModel(repository, SyncCoordinator(session, FakeSyncEngine(), repository, FakeNetworkMonitor()))
    }

    @Test
    fun showsLocalNotes() = runTest {
        assertEquals(listOf("a", "b"), viewModel().state.value.notes.map { it.localId })
    }

    @Test
    fun toggleFavoriteIsReflectedImmediately() = runTest {
        val vm = viewModel()

        vm.toggleFavorite("b", true)

        assertTrue(vm.state.value.notes.single { it.localId == "b" }.favorite)
        assertTrue(vm.state.value.notes.single { it.localId == "b" }.pending)
    }

    @Test
    fun folderShowsItsNotesAndSubfolders() = runTest {
        repository.save("w", "W", "", false, category = "work")
        repository.save("p", "P", "", false, category = "work/projects")
        repository.save("x", "X", "", false, category = "workshop")
        val vm = viewModel()

        vm.select(NoteFilter.Folder("work"))

        assertEquals(setOf("w", "p"), vm.state.value.notes.map { it.localId }.toSet())
        assertEquals("work", vm.state.value.newNoteCategory)
        assertEquals(2, vm.state.value.uncategorizedCount)
    }

    @Test
    fun favoritesFilter() = runTest {
        repository.setFavorite("b", true)
        val vm = viewModel()

        vm.select(NoteFilter.Favorites)

        assertEquals(listOf("b"), vm.state.value.notes.map { it.localId })
        assertEquals("", vm.state.value.newNoteCategory)
    }

    @Test
    fun searchNarrowsTheSelectedFolder() = runTest {
        repository.save("w", "Meeting", "agenda", false, category = "work")
        repository.save("h", "Meeting", "dentist", false)
        val vm = viewModel()

        vm.select(NoteFilter.Folder("work"))
        vm.search("MEET")
        assertEquals(listOf("w"), vm.state.value.notes.map { it.localId })

        vm.select(NoteFilter.All)
        assertEquals(setOf("w", "h"), vm.state.value.notes.map { it.localId }.toSet())

        vm.closeSearch()
        assertEquals(null, vm.state.value.query)
        assertEquals(4, vm.state.value.notes.size)
    }

    @Test
    fun folderTreeIncludesParentsInOrder() {
        val notes = listOf(
            localNote("1", category = "b/c/d"),
            localNote("2", category = "a b"),
            localNote("3", category = "B"),
            localNote("4", category = "a"),
            localNote("5"),
        )

        assertEquals(
            listOf(
                FolderItem("a", "a", 0, 1),
                FolderItem("a b", "a b", 0, 1),
                FolderItem("B", "B", 0, 1),
                FolderItem("b", "b", 0, 1),
                FolderItem("b/c", "c", 1, 1),
                FolderItem("b/c/d", "d", 2, 1),
            ),
            folderTree(notes),
        )
    }
}
