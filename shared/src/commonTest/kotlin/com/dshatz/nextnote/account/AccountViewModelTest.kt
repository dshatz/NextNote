package com.dshatz.nextnote.account

import com.dshatz.nextnote.FakeUserService
import com.dshatz.nextnote.loggedInSession
import com.dshatz.nextnote.session.SessionState
import com.dshatz.nextcloud.http.NextcloudException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class AccountViewModelTest {
    private val users = FakeUserService()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun showsProfileAndAvatarOfUserId() = runTest {
        val state = AccountViewModel(loggedInSession(), users).state.value

        assertEquals("Alice Liddell", state.displayName)
        assertEquals("alice@example.com", state.email)
        assertEquals("cloud.example.com", state.server)
        assertContentEquals(byteArrayOf(1, 2, 3), state.avatar)
        assertEquals(listOf("alice-id"), users.avatarRequests)
    }

    @Test
    fun keepsLoginNameWhenProfileCannotBeLoaded() = runTest {
        users.failure = NextcloudException.ServerError(503)

        val state = AccountViewModel(loggedInSession(), users).state.value

        assertEquals("alice", state.displayName)
        assertEquals("A", state.initial)
        assertNull(state.avatar)
    }

    @Test
    fun logoutClearsSession() = runTest {
        val session = loggedInSession()

        AccountViewModel(session, users).logout()

        assertEquals(SessionState.LoggedOut, session.state.value)
    }
}
