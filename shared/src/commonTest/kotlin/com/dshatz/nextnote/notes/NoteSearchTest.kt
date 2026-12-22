package com.dshatz.nextnote.notes

import com.dshatz.nextnote.localNote
import com.dshatz.nextnote.notes.list.parseSearchTerms
import com.dshatz.nextnote.notes.list.previewLines
import com.dshatz.nextnote.notes.list.searchNotes
import kotlin.test.Test
import kotlin.test.assertEquals

class NoteSearchTest {
    private val notes = listOf(
        localNote("1", title = "Groceries", content = "milk\neggs\nbread"),
        localNote("2", title = "Trip", content = "Buy MILK at the airport"),
        localNote("3", title = "Milk recipes", content = "pancakes"),
        localNote("4", title = "Work", content = "nothing", category = "Dairy/Milk"),
    )

    @Test
    fun parsesTermsIgnoringCaseAndExtraSpace() {
        assertEquals(listOf("milk", "eggs"), parseSearchTerms("  Milk   EGGS milk "))
        assertEquals(emptyList(), parseSearchTerms("   "))
    }

    @Test
    fun blankQueryKeepsAllNotes() {
        assertEquals(notes, searchNotes(notes, emptyList()))
    }

    @Test
    fun matchesTitleContentAndFolderWithTitleMatchesFirst() {
        assertEquals(listOf("3", "1", "2", "4"), searchNotes(notes, listOf("milk")).map { it.localId })
    }

    @Test
    fun everyTermMustMatch() {
        assertEquals(listOf("1"), searchNotes(notes, listOf("milk", "bread")).map { it.localId })
        assertEquals(listOf("1"), searchNotes(notes, listOf("grocer", "eggs")).map { it.localId })
    }

    @Test
    fun previewStartsAtFirstMatchingLine() {
        val content = "\n\nintro\n1\n2\n3\n4\n5\nthe Answer\nafter"
        assertEquals("intro\n1\n2\n3\n4", previewLines(content, emptyList()))
        assertEquals("the Answer\nafter", previewLines(content, listOf("answer")))
        assertEquals("intro\n1\n2\n3\n4", previewLines(content, listOf("missing")))
    }
}
