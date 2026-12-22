package com.dshatz.nextnote.notes

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import com.dshatz.nextnote.localNote
import com.dshatz.nextnote.notes.list.NoteCardRow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class NoteCardRowTest {
    @Test
    fun cardsInARowShareTheTallestHeight() = runComposeUiTest {
        val short = localNote("short", content = "one line")
        val tall = localNote("tall", content = "line 1\nline 2\nline 3\nline 4\nline 5")
        val alone = localNote("alone", content = "one line")
        setContent {
            MaterialTheme {
                // Rows live in a LazyColumn in the app, where the available height is unbounded.
                LazyColumn {
                    item { NoteCardRow(listOf(short, tall), columns = 3, onOpenNote = {}, onFavChanged = { _, _ -> }) }
                    item { NoteCardRow(listOf(alone), columns = 3, onOpenNote = {}, onFavChanged = { _, _ -> }) }
                }
            }
        }

        fun bounds(tag: String) = onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

        assertEquals(bounds("tall").height, bounds("short").height)
        assertEquals(bounds("tall").width, bounds("short").width)
        assertTrue(
            bounds("alone").height < bounds("short").height,
            "short card should be stretched beyond its natural height ${bounds("alone").height}",
        )
    }
}
