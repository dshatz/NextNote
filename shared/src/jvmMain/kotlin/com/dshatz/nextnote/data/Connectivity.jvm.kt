package com.dshatz.nextnote.data

import com.dshatz.nextcloud.ServerUrl
import dev.jordond.connectivity.Connectivity
import io.ktor.http.Url

/** There is no native network API on the JVM, so the user's own server is polled instead of third-party hosts. */
internal actual fun createConnectivity(server: ServerUrl): Connectivity {
    val url = Url(server.value)
    return Connectivity {
        urls("${url.protocol.name}://${url.host}")
        port = url.port
        pollingIntervalMs = 30.seconds
        timeoutMs = 5.seconds
    }
}
