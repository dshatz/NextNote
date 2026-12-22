package com.dshatz.nextnote.session

import com.dshatz.nextnote.di.USER_AGENT
import com.dshatz.nextcloud.Credentials
import com.dshatz.nextcloud.HttpLogging
import com.dshatz.nextcloud.NextcloudClient
import com.dshatz.nextcloud.ServerUrl
import com.dshatz.nextcloud.notes.NotesService
import com.dshatz.nextcloud.trash.TrashService
import com.dshatz.nextcloud.user.UserService
import com.dshatz.nextnote.data.LocalData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.koin.core.annotation.Single

internal enum class SessionState { Restoring, LoggedOut, LoggedIn }

@Single
internal class SessionManager(
    private val store: CredentialStore,
    private val localData: LocalData,
    private val logging: HttpLogging,
) {
    private val _state = MutableStateFlow(SessionState.Restoring)
    private var client: NextcloudClient? = null

    /** Server of the current session, null while logged out. */
    var server: ServerUrl? = null
        private set

    /** Login name of the current session, null while logged out. */
    var loginName: String? = null
        private set

    val state: StateFlow<SessionState> = _state

    val notes: NotesService
        get() = checkNotNull(client) { "Not logged in" }.notes

    val user: UserService
        get() = checkNotNull(client) { "Not logged in" }.user

    val trash: TrashService
        get() = checkNotNull(client) { "Not logged in" }.trash

    suspend fun restore() {
        if (_state.value == SessionState.Restoring) {
            val credentials = store.load()
            credentials?.let { localData.bindAccount(it) }
            open(credentials)
        }
    }

    suspend fun login(credentials: Credentials) {
        localData.bindAccount(credentials)
        store.save(credentials)
        open(credentials)
    }

    /** Forgets the account and deletes its local notes. */
    suspend fun logout() {
        store.clear()
        localData.wipe()
        open(null)
    }

    /** Drops revoked credentials but keeps local notes, so the same account can sign in again and sync them. */
    suspend fun expire() {
        store.clear()
        open(null)
    }

    private fun open(credentials: Credentials?) {
        client?.close()
        client = credentials?.let { NextcloudClient.create(it, USER_AGENT, logging) }
        server = credentials?.server
        loginName = credentials?.loginName
        _state.value = if (client != null) SessionState.LoggedIn else SessionState.LoggedOut
    }
}
