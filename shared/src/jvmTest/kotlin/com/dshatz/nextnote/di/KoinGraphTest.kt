package com.dshatz.nextnote.di

import com.dshatz.nextcloud.login.LoginFlow
import com.dshatz.nextcloud.notes.NotesService
import com.dshatz.nextcloud.trash.TrashService
import com.dshatz.nextnote.data.NetworkMonitor
import com.dshatz.nextnote.data.NotesRepository
import com.dshatz.nextnote.data.SyncCoordinator
import com.dshatz.nextnote.data.SyncEngine
import com.dshatz.nextnote.login.LoginViewModel
import com.dshatz.nextnote.navigation.NoteEditorRoute
import com.dshatz.nextnote.notes.editor.NoteEditorViewModel
import com.dshatz.nextnote.notes.list.NoteListViewModel
import com.dshatz.nextnote.notes.trash.TrashViewModel
import com.dshatz.nextnote.session.CredentialStore
import com.dshatz.nextnote.session.SessionManager
import org.koin.core.context.GlobalContext
import org.koin.core.context.stopKoin
import org.koin.core.parameter.parametersOf
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertSame

class KoinGraphTest {
    @AfterTest
    fun tearDown() = stopKoin()

    @Test
    fun resolvesEveryDefinition() {
        startNextNote(jvmDatabaseDriver(null))
        val koin = GlobalContext.get()

        koin.get<LoginFlow>()
        koin.get<CredentialStore>()
        koin.get<NotesService>()
        koin.get<TrashService>()
        koin.get<NotesRepository>()
        koin.get<SyncEngine>()
        koin.get<NetworkMonitor>()
        koin.get<SyncCoordinator>()
        koin.get<LoginViewModel>()
        koin.get<NoteListViewModel>()
        koin.get<TrashViewModel>()
        koin.get<NoteEditorViewModel> { parametersOf(NoteEditorRoute("local-id")) }
        assertSame(koin.get<SessionManager>(), koin.get<SessionManager>())
    }
}
