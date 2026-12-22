package com.dshatz.nextnote.data

import com.dshatz.nextcloud.Credentials
import com.dshatz.nextnote.db.NextNoteDatabase
import org.koin.core.annotation.Single

@Single
internal class SqlLocalData(private val database: NextNoteDatabase) : LocalData {

    override suspend fun bindAccount(credentials: Credentials) {
        durable { bind(credentials) }
    }

    override suspend fun wipe() {
        durable { database.transaction { clear() } }
    }

    private fun bind(credentials: Credentials) {
        val account = "${credentials.server}|${credentials.loginName}"
        database.transaction {
            if (database.syncMetaQueries.selectValue(ACCOUNT_KEY).executeAsOneOrNull() != account) {
                clear()
                database.syncMetaQueries.upsert(ACCOUNT_KEY, account)
            }
        }
    }

    private fun clear() {
        database.noteQueries.deleteAll()
        database.syncMetaQueries.deleteAll()
    }

    private companion object {
        const val ACCOUNT_KEY = "account"
    }
}
