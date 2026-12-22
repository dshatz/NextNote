package com.dshatz.nextnote.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dshatz.nextcloud.ServerUrl
import com.dshatz.nextcloud.login.LoginFlow
import com.dshatz.nextnote.session.SessionManager
import com.dshatz.nextnote.util.attempt
import com.dshatz.nextnote.util.userMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

internal sealed interface LoginPhase {
    data object Idle : LoginPhase
    data object Starting : LoginPhase
    data class AwaitingApproval(val loginUrl: String) : LoginPhase
    data class Failed(val message: String) : LoginPhase
}

internal data class LoginState(val server: String = "", val phase: LoginPhase = LoginPhase.Idle)

@KoinViewModel
internal class LoginViewModel(
    private val loginFlow: LoginFlow,
    private val session: SessionManager,
) : ViewModel() {
    private val _state = MutableStateFlow(LoginState())
    private var loginJob: Job? = null

    val state: StateFlow<LoginState> = _state

    fun onServerChange(server: String) = _state.update { it.copy(server = server) }

    fun login() {
        if (loginJob?.isActive == true) return
        loginJob = viewModelScope.launch {
            _state.update { it.copy(phase = LoginPhase.Starting) }
            val result = attempt {
                val challenge = loginFlow.start(ServerUrl.parse(_state.value.server))
                _state.update { it.copy(phase = LoginPhase.AwaitingApproval(challenge.loginUrl)) }
                session.login(challenge.awaitCredentials())
            }
            result.onFailure { error -> _state.update { it.copy(phase = LoginPhase.Failed(error.userMessage())) } }
        }
    }

    fun cancel() {
        loginJob?.cancel()
        _state.update { it.copy(phase = LoginPhase.Idle) }
    }
}
