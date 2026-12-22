package com.dshatz.nextnote.data

import com.dshatz.nextcloud.ServerUrl
import dev.jordond.connectivity.Connectivity

internal actual fun createConnectivity(server: ServerUrl): Connectivity = Connectivity()
