package com.dshatz.nextnote.data

import com.dshatz.nextcloud.Credentials

internal interface LocalData {
    /** Keeps local notes if they belong to [credentials]' account, otherwise wipes them. */
    suspend fun bindAccount(credentials: Credentials)

    suspend fun wipe()
}
