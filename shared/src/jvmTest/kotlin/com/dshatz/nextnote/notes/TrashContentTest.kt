package com.dshatz.nextnote.notes

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.dshatz.nextcloud.trash.TrashItem
import com.dshatz.nextnote.FakeNetworkMonitor
import com.dshatz.nextnote.FakeNotesRepository
import com.dshatz.nextnote.FakeSyncEngine
import com.dshatz.nextnote.FakeTrash
import com.dshatz.nextnote.FixedClock
import com.dshatz.nextnote.TrashedNotes
import com.dshatz.nextnote.data.SyncCoordinator
import com.dshatz.nextnote.di.jvmDatabaseDriver
import com.dshatz.nextnote.di.startNextNote
import com.dshatz.nextnote.loggedInSession
import com.dshatz.nextnote.notes.trash.TrashContent
import com.dshatz.nextnote.notes.trash.TrashViewModel
import kotlinx.coroutines.runBlocking
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

@OptIn(ExperimentalTestApi::class)
class TrashContentTest {
    private val now = Instant.fromEpochSeconds(1_700_000_000)
    private val trash = FakeTrash(
        TrashItem("Groceries.md.d1", "Groceries.md", "Notes/home/Groceries.md", now - 2.hours, false, 1, 1),
    )

    /** The account button in the top bar resolves its view model from Koin. */
    @BeforeTest
    fun setUp() {
        startNextNote(jvmDatabaseDriver(null))
    }

    @AfterTest
    fun tearDown() = stopKoin()

    private fun viewModel(): TrashViewModel {
        val repository = FakeNotesRepository()
        val sync = SyncCoordinator(runBlocking { loggedInSession() }, FakeSyncEngine(), repository, FakeNetworkMonitor())
        return TrashViewModel(TrashedNotes(trash), trash, sync, FixedClock(now))
    }

    @Test
    fun showsTrashedNotesAndDeletesAfterConfirmation() = runComposeUiTest {
        setContent { MaterialTheme { TrashContent(onOpenDrawer = null, viewModel = viewModel()) } }

        onNodeWithText("Groceries").assertExists()
        onNodeWithText("home · Deleted 2 h ago").assertExists()

        onAllNodesWithContentDescription("Delete permanently")[0].performClick()
        onNodeWithText("Delete permanently?").assertExists()
        onNodeWithText("Delete").performClick()

        assertEquals(listOf("Groceries.md"), trash.deleted.map { it.name })
        onNodeWithText("Trash is empty").assertExists()
    }

    @Test
    fun restoreRemovesTheCard() = runComposeUiTest {
        setContent { MaterialTheme { TrashContent(onOpenDrawer = null, viewModel = viewModel()) } }

        onAllNodesWithContentDescription("Restore")[0].performClick()

        assertEquals(listOf("Groceries.md"), trash.restored.map { it.name })
        onNodeWithText("Trash is empty").assertExists()
    }
}
