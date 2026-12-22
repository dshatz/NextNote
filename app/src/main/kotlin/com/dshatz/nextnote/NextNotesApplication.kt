package com.dshatz.nextnote

import android.app.Application
import android.content.pm.ApplicationInfo
import com.dshatz.nextcloud.HttpLogging
import com.dshatz.nextnote.di.androidDatabaseDriver
import com.dshatz.nextnote.di.startNextNote

class NextNotesApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val debuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        startNextNote(androidDatabaseDriver(this), if (debuggable) HttpLogging.Headers else HttpLogging.None)
    }
}
