package com.dshatz.nextnote.integration

import com.dshatz.nextcloud.ServerUrl
import com.dshatz.nextnote.data.ConnectivityNetworkMonitor
import com.dshatz.nextnote.testing.DockerNextcloud
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NetworkMonitorIntegrationTest {
    private val monitor = ConnectivityNetworkMonitor()
    private val server = DockerNextcloud.shared.server

    @Test
    fun reachableServerIsOnline() = runBlocking<Unit> {
        val online = withTimeout(30_000) { monitor.isOnline(server).first() }

        assertTrue(online)
    }

    @Test
    fun unreachableServerIsOffline() = runBlocking<Unit> {
        val online = withTimeout(30_000) { monitor.isOnline(ServerUrl.parse("http://127.0.0.1:1")).first() }

        assertFalse(online)
    }
}
