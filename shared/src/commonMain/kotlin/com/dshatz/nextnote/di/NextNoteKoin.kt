package com.dshatz.nextnote.di

import app.cash.sqldelight.db.SqlDriver
import com.dshatz.nextcloud.HttpLogging
import org.koin.core.annotation.KoinApplication
import org.koin.dsl.module
import org.koin.plugin.module.dsl.startKoin

@KoinApplication(modules = [AppModule::class])
internal object NextNoteKoin

public fun startNextNote(databaseDriver: SqlDriver, logging: HttpLogging = HttpLogging.None) {
    startKoin<NextNoteKoin> {
        modules(
            module {
                single { logging }
                single { databaseDriver }
            },
        )
    }
}
