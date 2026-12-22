package com.dshatz.nextnote.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dshatz.nextcloud.user.UserService
import com.dshatz.nextnote.session.SessionManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

/** Shown from the moment the screen opens using the login name, then replaced by the server profile once loaded. */
internal data class AccountState(
    val displayName: String,
    val email: String? = null,
    val server: String,
    /** Encoded image (PNG), null until loaded or when offline. */
    val avatar: ByteArray? = null,
) {
    val initial: String get() = displayName.firstOrNull()?.uppercase().orEmpty()

    override fun equals(other: Any?): Boolean = other is AccountState &&
        displayName == other.displayName && email == other.email && server == other.server &&
        avatar.contentEquals(other.avatar)

    override fun hashCode(): Int =
        ((displayName.hashCode() * 31 + email.hashCode()) * 31 + server.hashCode()) * 31 + avatar.contentHashCode()
}

@KoinViewModel
internal class AccountViewModel(
    private val session: SessionManager,
    private val users: UserService,
) : ViewModel() {
    private val _state = MutableStateFlow(
        AccountState(
            displayName = session.loginName.orEmpty(),
            server = session.server?.value?.substringAfter("://").orEmpty(),
        )
    )
    val state: StateFlow<AccountState> = _state

    init {
        viewModelScope.launch { load() }
    }

    /** Failures are ignored: the login name stays visible and the profile is fetched again next time. */
    private suspend fun load() {
        try {
            val profile = users.current()
            _state.update { it.copy(displayName = profile.displayName, email = profile.email) }
            val avatar = users.avatar(profile.id, AVATAR_SIZE)
            _state.update { it.copy(avatar = avatar) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    fun logout() {
        viewModelScope.launch { session.logout() }
    }

    private companion object {
        /** Large enough for the menu header on high-density screens. */
        const val AVATAR_SIZE = 256
    }
}
