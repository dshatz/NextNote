package com.dshatz.nextnote.data

import com.dshatz.nextnote.FakeNetworkMonitor
import com.dshatz.nextnote.FakeNotesRepository
import com.dshatz.nextnote.FakeSyncEngine
import com.dshatz.nextcloud.http.NextcloudException
import com.dshatz.nextnote.loggedInSession
import com.dshatz.nextnote.session.SessionState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class SyncCoordinatorTest {
    private val engine = FakeSyncEngine()
    private val repository = FakeNotesRepository()
    private val network = FakeNetworkMonitor()

    private suspend fun coordinator() = SyncCoordinator(loggedInSession(), engine, repository, network)

    @Test
    fun syncsOnceOnLogin() = runTest {
        val coordinator = coordinator()
        backgroundScope.launch { coordinator.run() }

        runCurrent()

        assertEquals(1, engine.calls)
        assertEquals(SyncStatus.Idle, coordinator.status.value)
    }

    @Test
    fun syncsPeriodically() = runTest {
        val coordinator = coordinator()
        backgroundScope.launch { coordinator.run() }
        runCurrent()

        advanceTimeBy(2.minutes + 1.seconds)

        assertEquals(2, engine.calls)
    }

    @Test
    fun localEditsTriggerASyncAfterTheyStopArriving() = runTest {
        val coordinator = coordinator()
        backgroundScope.launch { coordinator.run() }
        runCurrent()

        repository.pendingRevision.value = 1
        advanceTimeBy(500)
        repository.pendingRevision.value = 2
        advanceTimeBy(500)
        runCurrent()
        assertEquals(1, engine.calls)

        advanceTimeBy(1.seconds)

        assertEquals(2, engine.calls)
    }

    @Test
    fun regainingTheNetworkSyncsImmediately() = runTest {
        val coordinator = coordinator()
        backgroundScope.launch { coordinator.run() }
        runCurrent()
        assertEquals(1, engine.calls)

        network.online.value = false
        runCurrent()
        assertEquals(1, engine.calls)

        network.online.value = true
        runCurrent()

        assertEquals(2, engine.calls)
    }

    @Test
    fun reconnectingCutsTheBackoffWaitShort() = runTest {
        engine.failures += RuntimeException("offline")
        val coordinator = coordinator()
        backgroundScope.launch { coordinator.run() }
        runCurrent()
        assertEquals(SyncStatus.Failed("offline"), coordinator.status.value)

        network.online.value = false
        runCurrent()
        network.online.value = true
        runCurrent()

        assertEquals(2, engine.calls)
        assertEquals(SyncStatus.Idle, coordinator.status.value)
    }

    @Test
    fun beingOfflineAtStartDoesNotPreventTheFirstSync() = runTest {
        network.online.value = false
        val coordinator = coordinator()
        backgroundScope.launch { coordinator.run() }

        runCurrent()

        assertEquals(1, engine.calls)
    }

    @Test
    fun requestSyncTriggersImmediately() = runTest {
        val coordinator = coordinator()
        backgroundScope.launch { coordinator.run() }
        runCurrent()

        coordinator.requestSync()
        runCurrent()

        assertEquals(2, engine.calls)
    }

    @Test
    fun failuresAreReportedAndRetriedWithBackoff() = runTest {
        engine.failures += RuntimeException("offline")
        engine.failures += RuntimeException("offline")
        val coordinator = coordinator()
        backgroundScope.launch { coordinator.run() }

        runCurrent()
        assertEquals(1, engine.calls)
        assertEquals(SyncStatus.Failed("offline"), coordinator.status.value)

        advanceTimeBy(2.seconds)
        runCurrent()
        assertEquals(2, engine.calls)

        advanceTimeBy(4.seconds)
        runCurrent()
        assertEquals(3, engine.calls)
        assertEquals(SyncStatus.Idle, coordinator.status.value)
    }

    @Test
    fun revokedCredentialsExpireTheSessionWithoutRetrying() = runTest {
        engine.failures += NextcloudException.Unauthorized()
        val session = loggedInSession()
        val coordinator = SyncCoordinator(session, engine, repository, network)
        backgroundScope.launch { coordinator.run() }

        runCurrent()
        advanceTimeBy(1.minutes)

        assertEquals(SessionState.LoggedOut, session.state.value)
        assertEquals(1, engine.calls)
        assertIs<SyncStatus.Idle>(coordinator.status.value)
    }
}
