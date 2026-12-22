package com.dshatz.nextnote.data

import com.dshatz.nextcloud.ServerUrl
import dev.jordond.connectivity.Connectivity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single

@Single
internal class ConnectivityNetworkMonitor : NetworkMonitor {
    override fun isOnline(server: ServerUrl): Flow<Boolean> = flow {
        createConnectivity(server).use { connectivity ->
            connectivity.start()
            emitAll(connectivity.statusUpdates.map { it.isConnected })
        }
    }
}

internal expect fun createConnectivity(server: ServerUrl): Connectivity
