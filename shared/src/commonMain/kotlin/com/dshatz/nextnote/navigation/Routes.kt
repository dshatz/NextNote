package com.dshatz.nextnote.navigation

internal data object LoginRoute

internal data object NoteListRoute

/** Opens [noteId], or creates a new note in [category] when [noteId] is null. */
internal data class NoteEditorRoute(val noteId: String?, val category: String = "")
