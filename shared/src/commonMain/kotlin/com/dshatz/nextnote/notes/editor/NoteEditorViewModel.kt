package com.dshatz.nextnote.notes.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dshatz.nextnote.data.NotesRepository
import com.dshatz.nextnote.navigation.NoteEditorRoute
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

internal data class NoteEditorState(
    val title: String = "",
    val content: String = "",
    val favorite: Boolean = false,
    val finished: Boolean = false,
    /** False until an existing note has been read; the editor must not report edits before then. */
    val loaded: Boolean = false,
)

@OptIn(ExperimentalUuidApi::class)
@KoinViewModel
internal class NoteEditorViewModel(
    @InjectedParam route: NoteEditorRoute,
    private val repository: NotesRepository,
) : ViewModel() {
    private val noteId = route.noteId
    private val category = route.category
    private val localId = noteId ?: Uuid.random().toString()
    private val _state = MutableStateFlow(NoteEditorState(loaded = noteId == null))
    private val writeLock = Mutex()

    val state: StateFlow<NoteEditorState> = _state

    val isExisting: Boolean = noteId != null

    init {
        if (noteId != null) {
            viewModelScope.launch {
                val note = repository.get(noteId)
                _state.value = if (note != null) {
                    NoteEditorState(note.title, note.content, note.favorite, loaded = true)
                } else {
                    NoteEditorState(loaded = true)
                }
            }
        }
    }

    fun onTitleChange(title: String) = edit { copy(title = title) }

    fun onContentChange(content: String) = edit { copy(content = content) }

    fun onFavoriteChange(favorite: Boolean) = edit { copy(favorite = favorite) }

    fun delete() {
        viewModelScope.launch {
            writeLock.withLock { repository.delete(localId) }
            _state.update { it.copy(finished = true) }
        }
    }

    private fun edit(change: NoteEditorState.() -> NoteEditorState) {
        val edited = _state.updateAndGet(change)
        if (!isExisting && edited.title.isBlank() && edited.content.isBlank()) return
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            writeLock.withLock {
                repository.save(
                    localId, edited.title.ifBlank { edited.content.titleFallback() }, edited.content, edited.favorite, category,
                )
            }
        }
    }

    private fun String.titleFallback(): String =
        lineSequence().firstOrNull { it.isNotBlank() }?.trim()?.take(MAX_TITLE) ?: DEFAULT_TITLE

    private companion object {
        const val MAX_TITLE = 60
        const val DEFAULT_TITLE = "New note"
    }
}
