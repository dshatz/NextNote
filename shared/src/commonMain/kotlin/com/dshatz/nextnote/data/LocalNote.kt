package com.dshatz.nextnote.data

internal data class LocalNote(
    val localId: String,
    val title: String,
    val content: String,
    /** Folder path, segments separated by `/`; empty when the note is not in a folder. */
    val category: String,
    val favorite: Boolean,
    val readOnly: Boolean,
    val pending: Boolean,
)
