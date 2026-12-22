package com.dshatz.nextnote

import com.dshatz.nextcloud.Credentials
import com.dshatz.nextcloud.HttpLogging
import com.dshatz.nextcloud.ServerUrl
import com.dshatz.nextcloud.login.LoginChallenge
import com.dshatz.nextcloud.login.LoginFlow
import com.dshatz.nextcloud.notes.Note
import com.dshatz.nextcloud.notes.NoteChanges
import com.dshatz.nextcloud.notes.NoteDraft
import com.dshatz.nextcloud.notes.NotesService
import com.dshatz.nextcloud.notes.TrashedNote
import com.dshatz.nextcloud.trash.TrashItem
import com.dshatz.nextcloud.trash.TrashService
import com.dshatz.nextcloud.user.UserProfile
import com.dshatz.nextcloud.user.UserService
import com.dshatz.nextnote.data.LocalData
import com.dshatz.nextnote.data.LocalNote
import com.dshatz.nextnote.data.NetworkMonitor
import com.dshatz.nextnote.data.NotesRepository
import com.dshatz.nextnote.data.SyncEngine
import com.dshatz.nextnote.session.CredentialStore
import com.dshatz.nextnote.session.SessionManager
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.time.Instant

val testCredentials = Credentials(ServerUrl.parse("https://cloud.example.com"), "alice", "secret")

internal fun localNote(
    id: String,
    title: String = "Note $id",
    content: String = "content $id",
    favorite: Boolean = false,
    pending: Boolean = false,
    category: String = "",
) = LocalNote(id, title, content, category, favorite, readOnly = false, pending = pending)

internal class FakeCredentialStore(var stored: Credentials? = null) : CredentialStore {
    override suspend fun load() = stored
    override suspend fun save(credentials: Credentials) { stored = credentials }
    override suspend fun clear() { stored = null }
}

internal class FakeLocalData : LocalData {
    var boundTo: Credentials? = null
    var wipes = 0

    override suspend fun bindAccount(credentials: Credentials) { boundTo = credentials }
    override suspend fun wipe() { wipes++ }
}

internal suspend fun loggedInSession(
    store: FakeCredentialStore = FakeCredentialStore(testCredentials),
    localData: FakeLocalData = FakeLocalData(),
): SessionManager = SessionManager(store, localData, HttpLogging.None).also { it.restore() }

class FakeLoginChallenge(override val loginUrl: String = "https://cloud.example.com/login/v2/flow/abc") : LoginChallenge {
    val credentials = CompletableDeferred<Credentials>()
    override suspend fun awaitCredentials(): Credentials = credentials.await()
}

class FakeLoginFlow(val challenge: FakeLoginChallenge = FakeLoginChallenge()) : LoginFlow {
    var startedWith: ServerUrl? = null
    var failure: Exception? = null

    override suspend fun start(server: ServerUrl): LoginChallenge {
        startedWith = server
        failure?.let { throw it }
        return challenge
    }

    override fun close() = Unit
}

internal class FakeNotesRepository(initial: List<LocalNote> = emptyList()) : NotesRepository {
    private val notes = MutableStateFlow(initial)

    val saves = mutableListOf<LocalNote>()
    val deleted = mutableListOf<String>()
    var pendingRevision = MutableStateFlow(0L)

    val current: List<LocalNote> get() = notes.value

    override fun observeAll(): Flow<List<LocalNote>> = notes
    override fun observePendingRevision(): Flow<Long> = pendingRevision

    override suspend fun get(localId: String): LocalNote? = notes.value.firstOrNull { it.localId == localId }

    override suspend fun save(localId: String, title: String, content: String, favorite: Boolean, category: String) {
        val existing = notes.value.firstOrNull { it.localId == localId }
        val note = LocalNote(localId, title, content, existing?.category ?: category, favorite, readOnly = false, pending = true)
        saves += note
        notes.value = notes.value.filterNot { it.localId == localId } + note
    }

    override suspend fun setFavorite(localId: String, favorite: Boolean) {
        notes.value = notes.value.map { if (it.localId == localId) it.copy(favorite = favorite, pending = true) else it }
    }

    override suspend fun delete(localId: String) {
        deleted += localId
        notes.value = notes.value.filterNot { it.localId == localId }
    }
}

internal class FakeSyncEngine : SyncEngine {
    var calls = 0
    val failures = ArrayDeque<Exception>()

    override suspend fun sync() {
        calls++
        failures.removeFirstOrNull()?.let { throw it }
    }
}

internal class FakeNetworkMonitor(initiallyOnline: Boolean = true) : NetworkMonitor {
    val online = MutableStateFlow(initiallyOnline)

    override fun isOnline(server: ServerUrl): Flow<Boolean> = online
}

internal class FakeUserService(
    var profile: UserProfile = UserProfile("alice-id", "Alice Liddell", "alice@example.com"),
    var avatar: ByteArray = byteArrayOf(1, 2, 3),
) : UserService {
    var failure: Exception? = null
    val avatarRequests = mutableListOf<String>()

    override suspend fun current(): UserProfile {
        failure?.let { throw it }
        return profile
    }

    override suspend fun avatar(userId: String, size: Int): ByteArray {
        avatarRequests += userId
        failure?.let { throw it }
        return avatar
    }
}

internal class FixedClock(private val now: Instant) : Clock {
    override fun now() = now
}

internal class FakeTrash(vararg initial: TrashItem) : TrashService {
    val items = initial.toMutableList()
    val restored = mutableListOf<TrashItem>()
    val deleted = mutableListOf<TrashItem>()
    var failure: Exception? = null

    override suspend fun list(): List<TrashItem> = items.toList()
    override suspend fun download(item: TrashItem): ByteArray = ByteArray(0)

    override suspend fun restore(item: TrashItem) {
        failure?.let { throw it }
        restored += item
        items -= item
    }

    override suspend fun delete(item: TrashItem) {
        failure?.let { throw it }
        deleted += item
        items -= item
    }

    override suspend fun empty() = items.clear()
}

/** Only [trashed] is used by the trash screen. */
internal class TrashedNotes(private val trash: FakeTrash) : NotesService {
    override suspend fun trashed() = trash.items.map {
        TrashedNote(it.name.removeSuffix(".md"), it.originalPath.removePrefix("Notes/").substringBeforeLast('/', ""), it)
    }
    override suspend fun list(category: String?): List<Note> = unused()
    override suspend fun changesSince(token: Long?): NoteChanges = unused()
    override suspend fun get(id: Long): Note = unused()
    override suspend fun create(draft: NoteDraft): Note = unused()
    override suspend fun update(note: Note, draft: NoteDraft): Note = unused()
    override suspend fun delete(id: Long) = unused()

    private fun unused(): Nothing = error("Not used by the trash screen")
}
