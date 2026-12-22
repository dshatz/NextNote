package com.dshatz.nextnote.data

import kotlinx.coroutines.flow.Flow

internal interface NotesRepository {
    fun observeAll(): Flow<List<LocalNote>>

    /** Emits a changing value whenever there are unsynced local changes, and 0 when there are none. */
    fun observePendingRevision(): Flow<Long>

    suspend fun get(localId: String): LocalNote?

    /**
     * Creates the note if [localId] is unknown, otherwise updates the fields that differ.
     * [category] is only used when creating the note.
     */
    suspend fun save(localId: String, title: String, content: String, favorite: Boolean, category: String = "")

    suspend fun setFavorite(localId: String, favorite: Boolean)

    suspend fun delete(localId: String)
}
