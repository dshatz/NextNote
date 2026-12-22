package com.dshatz.nextnote.di

import com.dshatz.nextcloud.HttpLogging
import com.dshatz.nextcloud.login.LoginFlow
import app.cash.sqldelight.db.SqlDriver
import com.dshatz.nextnote.db.NextNoteDatabase
import com.russhwolf.settings.Settings
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import kotlin.time.Clock

internal const val USER_AGENT = "NextNote"

@Module
@ComponentScan("com.dshatz.nextnote")
internal class AppModule {
    @Single
    fun settings(): Settings = Settings()

    @Single
    fun database(driver: SqlDriver): NextNoteDatabase = NextNoteDatabase(driver)

    @Single
    fun clock(): Clock = Clock.System

    @Single
    fun loginFlow(logging: HttpLogging): LoginFlow = LoginFlow(USER_AGENT, logging)
}
