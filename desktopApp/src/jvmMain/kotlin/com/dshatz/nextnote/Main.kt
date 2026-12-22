package com.dshatz.nextnote

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.dshatz.nextnote.App
import com.dshatz.nextcloud.HttpLogging
import com.dshatz.nextnote.di.jvmDatabaseDriver
import com.dshatz.nextnote.di.startNextNote
import java.io.File

fun main() {
    startNextNote(jvmDatabaseDriver(databaseFile()), httpLogging())
    application {
        Window(onCloseRequest = ::exitApplication, title = "NextNote") {
            CompositionLocalProvider(LocalUriHandler provides SystemBrowser) {
                App()
            }
        }
    }
}

private fun httpLogging(): HttpLogging =
    System.getenv("NEXTNOTE_HTTP_LOG")
        ?.let { value -> HttpLogging.entries.firstOrNull { it.name.equals(value, ignoreCase = true) } }
        ?: HttpLogging.Headers

private fun databaseFile(): File = File(System.getProperty("user.home"), ".nextnote/nextnote.db")
