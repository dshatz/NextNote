package com.dshatz.nextnote

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.dshatz.nextnote.data.SyncCoordinator
import com.dshatz.nextnote.login.LoginScreen
import com.dshatz.nextnote.navigation.LoginRoute
import com.dshatz.nextnote.navigation.NoteEditorRoute
import com.dshatz.nextnote.navigation.NoteListRoute
import com.dshatz.nextnote.notes.editor.NoteEditorScreen
import com.dshatz.nextnote.notes.list.NoteListScreen
import com.dshatz.nextnote.session.SessionManager
import com.dshatz.nextnote.session.SessionState
import com.dshatz.nextnote.theme.NextNoteTheme
import org.koin.compose.koinInject

@Composable
public fun App() {
    NextNoteTheme {
        Surface(Modifier.fillMaxSize()) {
            val session = koinInject<SessionManager>()
            val sync = koinInject<SyncCoordinator>()
            val state by session.state.collectAsState()

            LaunchedEffect(Unit) { session.restore() }
            LaunchedEffect(Unit) { sync.run() }

            key(state) {
                when (state) {
                    SessionState.Restoring -> Unit
                    SessionState.LoggedOut -> AppNavigation(LoginRoute)
                    SessionState.LoggedIn -> AppNavigation(NoteListRoute)
                }
            }
        }
    }
}

@Composable
private fun AppNavigation(start: Any) {
    val backStack = remember { mutableStateListOf(start) }
    val back = { backStack.removeLastOrNull(); Unit }

    NavDisplay(
        backStack = backStack,
        onBack = back,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<LoginRoute> { LoginScreen() }
            entry<NoteListRoute> {
                NoteListScreen(
                    onOpenNote = { backStack.add(NoteEditorRoute(it)) },
                    onCreateNote = { category -> backStack.add(NoteEditorRoute(null, category)) },
                )
            }
            entry<NoteEditorRoute> { route -> NoteEditorScreen(route, onFinished = back) }
        },
    )
}
