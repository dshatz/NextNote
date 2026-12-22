package com.dshatz.nextnote.notes

import com.dshatz.nextnote.FakeNotesRepository
import com.dshatz.nextnote.localNote
import com.dshatz.nextnote.navigation.NoteEditorRoute
import com.dshatz.nextnote.notes.editor.NoteEditorViewModel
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
class NoteEditorViewModelTest {
    private val repository = FakeNotesRepository(listOf(localNote("1", title = "Groceries", content = "milk", favorite = true)))

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun loadsExistingNote() = runTest {
        val state = NoteEditorViewModel(NoteEditorRoute("1"), repository).state.value

        assertEquals("Groceries", state.title)
        assertEquals("milk", state.content)
        assertTrue(state.favorite)
    }

    @Test
    fun isLoadedOnceTheNoteIsRead() = runTest {
        assertTrue(NoteEditorViewModel(NoteEditorRoute("1"), repository).state.value.loaded)
        assertTrue(NoteEditorViewModel(NoteEditorRoute("missing"), repository).state.value.loaded)
        assertTrue(NoteEditorViewModel(NoteEditorRoute(null), repository).state.value.loaded)
    }

    @Test
    fun everyEditIsSavedImmediately() = runTest {
        val vm = NoteEditorViewModel(NoteEditorRoute("1"), repository)

        vm.onContentChange("milk, eggs")

        val saved = repository.saves.single()
        assertEquals("1", saved.localId)
        assertEquals("Groceries", saved.title)
        assertEquals("milk, eggs", saved.content)
    }

    @Test
    fun newNoteIsNotCreatedUntilThereIsContent() = runTest {
        val vm = NoteEditorViewModel(NoteEditorRoute(null), repository)
        vm.onTitleChange("  ")

        assertTrue(repository.saves.isEmpty())

        vm.onContentChange("hello")

        assertEquals("hello", repository.saves.single().content)
    }

    @Test
    fun consecutiveEditsOfNewNoteUpdateTheSameNote() = runTest {
        val vm = NoteEditorViewModel(NoteEditorRoute(null), repository)

        vm.onContentChange("a")
        vm.onContentChange("ab")

        assertEquals(1, repository.saves.map { it.localId }.toSet().size)
        assertEquals("ab", repository.saves.last().content)
    }

    @Test
    fun blankTitleFallsBackToFirstContentLine() = runTest {
        val vm = NoteEditorViewModel(NoteEditorRoute(null), repository)

        vm.onContentChange("\nFirst line\nsecond")

        assertEquals("First line", repository.saves.single().title)
    }

    @Test
    fun deleteRemovesNoteAndFinishes() = runTest {
        val vm = NoteEditorViewModel(NoteEditorRoute("1"), repository)

        vm.delete()

        assertEquals(listOf("1"), repository.deleted)
        assertTrue(vm.state.value.finished)
    }
}
