package com.dshatz.nextnote.notes

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import com.dshatz.nextnote.FakeNotesRepository
import com.dshatz.nextnote.localNote
import com.dshatz.nextnote.navigation.NoteEditorRoute
import com.dshatz.nextnote.notes.editor.NoteEditorScreen
import com.dshatz.nextnote.notes.editor.NoteEditorViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class NoteEditorScreenTest {
    @Test
    fun typingInTheEditorSavesTheContent() = runComposeUiTest {
        val repository = FakeNotesRepository(listOf(localNote("1", title = "Groceries", content = "milk")))
        val viewModel = NoteEditorViewModel(NoteEditorRoute("1"), repository)
        setContent { MaterialTheme { NoteEditorScreen(NoteEditorRoute("1"), onFinished = {}, viewModel = viewModel) } }
        waitForIdle()

        assertTrue(repository.saves.isEmpty(), "opening a note must not save it: ${repository.saves}")

        onNode(hasSetTextAction()).performTextInput(" and eggs")
        waitForIdle()

        val saved = repository.saves.last()
        assertEquals("1", saved.localId)
        assertTrue("eggs" in saved.content, "saved content: ${saved.content}")
        assertTrue("milk" in saved.content, "saved content: ${saved.content}")
    }

    @Test
    fun typingInANewNoteCreatesIt() = runComposeUiTest {
        val repository = FakeNotesRepository()
        val viewModel = NoteEditorViewModel(NoteEditorRoute(null, category = "work"), repository)
        setContent { MaterialTheme { NoteEditorScreen(NoteEditorRoute(null), onFinished = {}, viewModel = viewModel) } }
        waitForIdle()

        onNode(hasSetTextAction()).performTextInput("hello")
        waitForIdle()

        assertEquals("hello", repository.current.single().content)
        assertEquals("work", repository.current.single().category)
    }
}
