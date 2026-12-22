package com.dshatz.nextnote.notes.trash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dshatz.nextcloud.notes.NotesService
import com.dshatz.nextcloud.notes.TrashedNote
import com.dshatz.nextcloud.trash.TrashService
import com.dshatz.nextnote.data.SyncCoordinator
import com.dshatz.nextnote.util.attempt
import com.dshatz.nextnote.util.userMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** A trashed note with a ready-to-show deletion time. */
internal data class TrashEntry(val note: TrashedNote, val deleted: String)

internal data class TrashState(
    val entries: List<TrashEntry> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
)

/** Trashed notes live only on the server, so this screen needs a connection. */
@KoinViewModel
internal class TrashViewModel(
    private val notes: NotesService,
    private val trash: TrashService,
    private val sync: SyncCoordinator,
    private val clock: Clock,
) : ViewModel() {
    private val _state = MutableStateFlow(TrashState())
    val state: StateFlow<TrashState> = _state.asStateFlow()

    fun refresh() = reloadAfter { }

    /** The note reappears in the note list after the sync this triggers. */
    fun restore(note: TrashedNote) = reloadAfter {
        trash.restore(note.item)
        sync.requestSync()
    }

    fun deletePermanently(note: TrashedNote) = reloadAfter { trash.delete(note.item) }

    private fun reloadAfter(action: suspend () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            attempt {
                action()
                notes.trashed()
            }.onSuccess { trashed ->
                val now = clock.now()
                _state.value = TrashState(trashed.map { TrashEntry(it, deletedAgo(it.item.deletedAt, now)) })
            }.onFailure { error ->
                _state.update { it.copy(loading = false, error = error.userMessage()) }
            }
        }
    }
}

internal fun deletedAgo(deletedAt: Instant, now: Instant): String {
    val elapsed = now - deletedAt
    return when {
        elapsed < 1.minutes -> "Deleted just now"
        elapsed < 1.hours -> "Deleted ${elapsed.inWholeMinutes} min ago"
        elapsed < 1.days -> "Deleted ${elapsed.inWholeHours} h ago"
        elapsed < 2.days -> "Deleted yesterday"
        else -> "Deleted ${elapsed.inWholeDays} days ago"
    }
}
