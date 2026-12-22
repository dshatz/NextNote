package com.dshatz.nextnote.notes

import com.dshatz.nextcloud.http.NextcloudException
import com.dshatz.nextcloud.trash.TrashItem
import com.dshatz.nextnote.FakeNetworkMonitor
import com.dshatz.nextnote.FakeNotesRepository
import com.dshatz.nextnote.FakeSyncEngine
import com.dshatz.nextnote.FakeTrash
import com.dshatz.nextnote.FixedClock
import com.dshatz.nextnote.TrashedNotes
import com.dshatz.nextnote.data.SyncCoordinator
import com.dshatz.nextnote.loggedInSession
import com.dshatz.nextnote.notes.trash.TrashViewModel
import com.dshatz.nextnote.notes.trash.deletedAgo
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
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class TrashViewModelTest {
    private val now = Instant.fromEpochSeconds(1_700_000_000)
    private val trash = FakeTrash(
        trashItem("Groceries", deletedAgo = 5.minutes),
        trashItem("Old plan", deletedAgo = 3.days),
    )

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private suspend fun viewModel(): TrashViewModel {
        val repository = FakeNotesRepository()
        val sync = SyncCoordinator(loggedInSession(), FakeSyncEngine(), repository, FakeNetworkMonitor())
        return TrashViewModel(TrashedNotes(trash), trash, sync, FixedClock(now))
    }

    private fun trashItem(title: String, deletedAgo: Duration) = TrashItem(
        id = "$title.md.d1", name = "$title.md", originalPath = "Notes/$title.md",
        deletedAt = now - deletedAgo, isFolder = false, size = 1, fileId = title.hashCode().toLong(),
    )

    @Test
    fun refreshLoadsTrashedNotes() = runTest {
        val vm = viewModel()

        vm.refresh()

        val state = vm.state.value
        assertEquals(listOf("Groceries" to "Deleted 5 min ago", "Old plan" to "Deleted 3 days ago"), state.entries.map { it.note.title to it.deleted })
        assertFalse(state.loading)
        assertNull(state.error)
    }

    @Test
    fun restoreRemovesTheNoteFromTrash() = runTest {
        val vm = viewModel().apply { refresh() }

        vm.restore(vm.state.value.entries.first().note)

        assertEquals(listOf("Groceries.md"), trash.restored.map { it.name })
        assertEquals(listOf("Old plan"), vm.state.value.entries.map { it.note.title })
    }

    @Test
    fun deletePermanentlyRemovesTheNoteFromTrash() = runTest {
        val vm = viewModel().apply { refresh() }

        vm.deletePermanently(vm.state.value.entries.last().note)

        assertEquals(listOf("Old plan.md"), trash.deleted.map { it.name })
        assertEquals(listOf("Groceries"), vm.state.value.entries.map { it.note.title })
    }

    @Test
    fun failureKeepsTheListAndShowsAnError() = runTest {
        val vm = viewModel().apply { refresh() }
        trash.failure = NextcloudException.Forbidden()

        vm.deletePermanently(vm.state.value.entries.first().note)

        assertEquals(2, vm.state.value.entries.size)
        assertEquals("Forbidden, the resource may be read-only", vm.state.value.error)
        assertFalse(vm.state.value.loading)
    }

    @Test
    fun deletionTimeIsRelative() {
        fun label(ago: Duration) = deletedAgo(now - ago, now)

        assertEquals("Deleted just now", label(30.seconds))
        assertEquals("Deleted 59 min ago", label(59.minutes))
        assertEquals("Deleted 5 h ago", label(5.hours))
        assertEquals("Deleted yesterday", label(30.hours))
        assertEquals("Deleted 12 days ago", label(12.days))
    }
}
