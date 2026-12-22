package com.dshatz.nextnote.session

import com.dshatz.nextcloud.Credentials
import com.dshatz.nextcloud.ServerUrl
import com.russhwolf.settings.Settings
import org.koin.core.annotation.Single

@Single
internal class SettingsCredentialStore(private val settings: Settings) : CredentialStore {

    override suspend fun load(): Credentials? {
        val server = settings.getStringOrNull(SERVER) ?: return null
        val loginName = settings.getStringOrNull(LOGIN_NAME) ?: return null
        val appPassword = settings.getStringOrNull(APP_PASSWORD) ?: return null
        return Credentials(ServerUrl.parse(server), loginName, appPassword)
    }

    override suspend fun save(credentials: Credentials) {
        settings.putString(SERVER, credentials.server.value)
        settings.putString(LOGIN_NAME, credentials.loginName)
        settings.putString(APP_PASSWORD, credentials.appPassword)
    }

    override suspend fun clear() {
        settings.remove(SERVER)
        settings.remove(LOGIN_NAME)
        settings.remove(APP_PASSWORD)
    }

    private companion object {
        const val SERVER = "server"
        const val LOGIN_NAME = "login_name"
        const val APP_PASSWORD = "app_password"
    }
}
