package com.dshatz.nextnote.data

import com.dshatz.nextcloud.ServerUrl
import com.dshatz.nextcloud.http.NextcloudException
import com.dshatz.nextnote.session.SessionManager
import com.dshatz.nextnote.session.SessionState
import com.dshatz.nextnote.util.attempt
import com.dshatz.nextnote.util.userMessage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import org.koin.core.annotation.Single
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** Keeps the local database and the server in sync while the user is logged in. */
@Single
internal class SyncCoordinator(
    private val session: SessionManager,
    private val engine: SyncEngine,
    private val repository: NotesRepository,
    private val network: NetworkMonitor,
) {
    private val manualTriggers = Channel<Unit>(Channel.CONFLATED)
    private val _status = MutableStateFlow<SyncStatus>(SyncStatus.Idle)

    val status: StateFlow<SyncStatus> = _status

    fun requestSync() {
        manualTriggers.trySend(Unit)
    }

    /**
     * Runs until cancelled. Syncs on login, after local edits, when the network comes back, on [requestSync]
     * and periodically. The network monitor only adds triggers, it never blocks a sync attempt.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun run() {
        session.state.collectLatest { state ->
            val server = session.server
            if (state == SessionState.LoggedIn && server != null) {
                merge(localEdits(), manualTriggers.receiveAsFlow(), periodic(), networkRegained(server))
                    .collectLatest { syncUntilDone() }
            } else {
                _status.value = SyncStatus.Idle
            }
        }
    }

    @OptIn(FlowPreview::class)
    private fun localEdits(): Flow<Unit> =
        repository.observePendingRevision()
            .distinctUntilChanged()
            .filter { it > 0 }
            .debounce(EDIT_DEBOUNCE)
            .map { }

    private fun networkRegained(server: ServerUrl): Flow<Unit> = flow {
        var wasOnline: Boolean? = null
        network.isOnline(server).collect { online ->
            if (online && wasOnline == false) emit(Unit)
            wasOnline = online
        }
    }

    private fun periodic(): Flow<Unit> = flow {
        while (true) {
            emit(Unit)
            delay(PERIOD)
        }
    }

    private suspend fun syncUntilDone() {
        var backoff = INITIAL_BACKOFF
        while (true) {
            _status.value = SyncStatus.Syncing
            val failure = attempt { engine.sync() }.exceptionOrNull() ?: run {
                _status.value = SyncStatus.Idle
                return
            }
            if (failure is NextcloudException.Unauthorized) {
                session.expire()
                return
            }
            _status.value = SyncStatus.Failed(failure.userMessage())
            delay(backoff)
            backoff = minOf(backoff * 2, MAX_BACKOFF)
        }
    }

    private companion object {
        val EDIT_DEBOUNCE: Duration = 1.seconds
        val PERIOD: Duration = 2.minutes
        val INITIAL_BACKOFF: Duration = 2.seconds
        val MAX_BACKOFF: Duration = 5.minutes
    }
}
