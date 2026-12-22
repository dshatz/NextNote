package com.dshatz.nextnote.data

internal interface SyncEngine {
    /** Pushes local changes, then pulls remote ones. Throws if the server cannot be reached. */
    suspend fun sync()
}
