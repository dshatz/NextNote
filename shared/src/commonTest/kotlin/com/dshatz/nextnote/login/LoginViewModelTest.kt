package com.dshatz.nextnote.login

import com.dshatz.nextnote.FakeCredentialStore
import com.dshatz.nextnote.FakeLocalData
import com.dshatz.nextnote.FakeLoginFlow
import com.dshatz.nextcloud.HttpLogging
import com.dshatz.nextcloud.ServerUrl
import com.dshatz.nextcloud.http.NextcloudException
import com.dshatz.nextnote.session.SessionManager
import com.dshatz.nextnote.session.SessionState
import com.dshatz.nextnote.testCredentials
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    private val loginFlow = FakeLoginFlow()
    private val store = FakeCredentialStore()
    private val session = SessionManager(store, FakeLocalData(), HttpLogging.None)
    private val viewModel get() = LoginViewModel(loginFlow, session)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun startsAtIdle() = runTest {
        assertEquals(LoginState(), viewModel.state.value)
    }

    @Test
    fun loginShowsBrowserUrlThenStoresCredentialsOnApproval() = runTest {
        val vm = viewModel
        vm.onServerChange("cloud.example.com")

        vm.login()

        assertEquals(ServerUrl.parse("cloud.example.com"), loginFlow.startedWith)
        assertEquals(LoginPhase.AwaitingApproval(loginFlow.challenge.loginUrl), vm.state.value.phase)

        loginFlow.challenge.credentials.complete(testCredentials)

        assertEquals(testCredentials, store.stored)
        assertEquals(SessionState.LoggedIn, session.state.value)
    }

    @Test
    fun blankServerFails() = runTest {
        val vm = viewModel
        vm.onServerChange("   ")

        vm.login()

        assertIs<LoginPhase.Failed>(vm.state.value.phase)
    }

    @Test
    fun startFailureIsShown() = runTest {
        loginFlow.failure = NextcloudException.ServerError(500)
        val vm = viewModel
        vm.onServerChange("cloud.example.com")

        vm.login()

        assertEquals(LoginPhase.Failed("Unexpected server response: 500"), vm.state.value.phase)
        assertEquals(null, store.stored)
    }

    @Test
    fun cancelReturnsToIdleAndIgnoresLateApproval() = runTest {
        val vm = viewModel
        vm.onServerChange("cloud.example.com")
        vm.login()

        vm.cancel()
        loginFlow.challenge.credentials.complete(testCredentials)

        assertEquals(LoginPhase.Idle, vm.state.value.phase)
        assertEquals(null, store.stored)
    }
}
