package com.dshatz.nextnote.session

import com.dshatz.nextcloud.Credentials

internal interface CredentialStore {
    suspend fun load(): Credentials?
    suspend fun save(credentials: Credentials)
    suspend fun clear()
}
