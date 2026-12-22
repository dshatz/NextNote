package com.dshatz.nextnote.notes.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dshatz.nextnote.data.LocalNote
import com.dshatz.nextnote.data.NotesRepository
import com.dshatz.nextnote.data.SyncCoordinator
import com.dshatz.nextnote.data.SyncStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

/** Which notes the list shows. */
internal sealed interface NoteFilter {
    data object All : NoteFilter
    data object Favorites : NoteFilter
    data object Uncategorized : NoteFilter

    /** Notes in the server's trash bin, not stored locally. */
    data object Trash : NoteFilter

    /** Notes in [path] and its subfolders. */
    data class Folder(val path: String) : NoteFilter
}

/** A folder in the drawer. [count] includes notes in subfolders. */
internal data class FolderItem(val path: String, val name: String, val depth: Int, val count: Int)

internal data class NoteListState(
    val notes: List<LocalNote> = emptyList(),
    val filter: NoteFilter = NoteFilter.All,
    val folders: List<FolderItem> = emptyList(),
    val allCount: Int = 0,
    val favoriteCount: Int = 0,
    val uncategorizedCount: Int = 0,
    val loading: Boolean = false,
    val error: String? = null,
    /** Text typed into the search field; null when search is closed. */
    val query: String? = null,
) {
    val searchTerms: List<String> get() = parseSearchTerms(query.orEmpty())

    val title: String
        get() = when (filter) {
            NoteFilter.All -> "All notes"
            NoteFilter.Favorites -> "Favorites"
            NoteFilter.Uncategorized -> "Uncategorized"
            NoteFilter.Trash -> "Trash"
            is NoteFilter.Folder -> filter.path.substringAfterLast(FOLDER_SEPARATOR)
        }

    /** Folder that a note created from this screen goes into. */
    val newNoteCategory: String
        get() = (filter as? NoteFilter.Folder)?.path.orEmpty()
}

@KoinViewModel
internal class NoteListViewModel(
    private val repository: NotesRepository,
    private val sync: SyncCoordinator,
) : ViewModel() {
    private val filter = MutableStateFlow<NoteFilter>(NoteFilter.All)
    private val query = MutableStateFlow<String?>(null)

    val state: StateFlow<NoteListState> =
        combine(repository.observeAll(), sync.status, filter, query) { notes, status, filter, query ->
            NoteListState(
                notes = searchNotes(notes.filter { it.matches(filter) }, parseSearchTerms(query.orEmpty())),
                filter = filter,
                folders = folderTree(notes),
                allCount = notes.size,
                favoriteCount = notes.count { it.favorite },
                uncategorizedCount = notes.count { it.category.isEmpty() },
                loading = status is SyncStatus.Syncing,
                error = (status as? SyncStatus.Failed)?.message,
                query = query,
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, NoteListState())

    fun select(filter: NoteFilter) {
        this.filter.value = filter
    }

    /** Opens search, or updates its text when already open. */
    fun search(query: String) {
        this.query.value = query
    }

    fun closeSearch() {
        query.value = null
    }

    fun refresh() = sync.requestSync()

    fun toggleFavorite(localId: String, favorite: Boolean) {
        viewModelScope.launch { repository.setFavorite(localId, favorite) }
    }
}

private const val FOLDER_SEPARATOR = '/'

private fun LocalNote.matches(filter: NoteFilter): Boolean = when (filter) {
    NoteFilter.All -> true
    NoteFilter.Favorites -> favorite
    NoteFilter.Uncategorized -> category.isEmpty()
    NoteFilter.Trash -> false
    is NoteFilter.Folder -> category.isIn(filter.path)
}

private fun String.isIn(folder: String) = this == folder || startsWith(folder + FOLDER_SEPARATOR)

/** Every folder that holds notes, plus their parents, in tree order. */
internal fun folderTree(notes: List<LocalNote>): List<FolderItem> {
    val paths = notes.asSequence()
        .map { it.category }
        .filter { it.isNotEmpty() }
        .flatMap { category ->
            val segments = category.split(FOLDER_SEPARATOR)
            segments.indices.map { segments.subList(0, it + 1) }
        }
        .toSet()
        .sortedWith(::compareSegments)
    return paths.map { segments ->
        val path = segments.joinToString(FOLDER_SEPARATOR.toString())
        FolderItem(
            path = path,
            name = segments.last(),
            depth = segments.size - 1,
            count = notes.count { it.category.isIn(path) },
        )
    }
}

private fun compareSegments(a: List<String>, b: List<String>): Int {
    for (i in 0 until minOf(a.size, b.size)) {
        val byName = a[i].compareTo(b[i], ignoreCase = true).takeIf { it != 0 } ?: a[i].compareTo(b[i])
        if (byName != 0) return byName
    }
    return a.size - b.size
}
