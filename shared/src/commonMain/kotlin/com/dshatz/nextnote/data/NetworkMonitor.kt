package com.dshatz.nextnote.data

import com.dshatz.nextcloud.ServerUrl
import kotlinx.coroutines.flow.Flow

internal interface NetworkMonitor {
    /** Emits whether the network is reachable, starting with the current state, for as long as it is collected. */
    fun isOnline(server: ServerUrl): Flow<Boolean>
}
