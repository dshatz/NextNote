package com.dshatz.nextnote.notes.list

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import kotlin.math.max
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.launch
import com.dshatz.nextnote.notes.trash.TrashContent
import nextnote.shared.generated.resources.ic_delete
import nextnote.shared.generated.resources.ic_folder
import nextnote.shared.generated.resources.ic_inbox
import nextnote.shared.generated.resources.ic_menu
import nextnote.shared.generated.resources.ic_notes
import nextnote.shared.generated.resources.ic_refresh
import nextnote.shared.generated.resources.ic_back
import nextnote.shared.generated.resources.ic_close
import nextnote.shared.generated.resources.ic_search
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import com.dshatz.nextnote.widget.onDesktopEsc
import org.jetbrains.compose.resources.DrawableResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dshatz.nextnote.account.AccountMenuButton
import com.dshatz.nextnote.data.LocalNote
import com.dshatz.nextnote.widget.StarToggle
import com.mohamedrejeb.richeditor.annotation.ExperimentalRichTextApi
import com.mohamedrejeb.richeditor.model.rememberRichTextState
import com.mohamedrejeb.richeditor.ui.material.RichText
import nextnote.shared.generated.resources.Res
import nextnote.shared.generated.resources.ic_add
import nextnote.shared.generated.resources.ic_star
import nextnote.shared.generated.resources.ic_star_filled
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel

private val CardMinWidth = 200.dp
private val CardSpacing = 5.dp

/** At or above this width the folder drawer is always shown next to the notes. */
private val PermanentDrawerMinWidth = 600.dp

@Composable
internal fun NoteListScreen(
    onOpenNote: (String) -> Unit,
    onCreateNote: (category: String) -> Unit,
    viewModel: NoteListViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val listState = rememberLazyListState()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth >= PermanentDrawerMinWidth) {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet(Modifier.width(280.dp)) {
                        FolderDrawerContent(state, onSelect = viewModel::select)
                    }
                },
            ) {
                NoteListContent(state, listState, viewModel, onOpenNote, onCreateNote, onOpenDrawer = null)
            }
        } else {
            val drawerState = rememberDrawerState(DrawerValue.Closed)
            val scope = rememberCoroutineScope()
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(drawerState) {
                        FolderDrawerContent(state, onSelect = {
                            viewModel.select(it)
                            scope.launch { drawerState.close() }
                        })
                    }
                },
            ) {
                NoteListContent(
                    state, listState, viewModel, onOpenNote, onCreateNote,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                )
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun NoteListContent(
    state: NoteListState,
    listState: LazyListState,
    viewModel: NoteListViewModel,
    onOpenNote: (String) -> Unit,
    onCreateNote: (category: String) -> Unit,
    onOpenDrawer: (() -> Unit)?,
) {
    if (state.filter == NoteFilter.Trash) {
        TrashContent(onOpenDrawer)
        return
    }
    Scaffold(
        topBar = {
            val query = state.query
            if (query != null) {
                SearchTopBar(query, onQueryChange = viewModel::search, onClose = viewModel::closeSearch)
            } else {
                TopAppBar(
                    title = { Text(state.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    navigationIcon = {
                        if (onOpenDrawer != null) {
                            IconButton(onClick = onOpenDrawer) {
                                Icon(painterResource(Res.drawable.ic_menu), contentDescription = "Folders")
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.search("") }) {
                            Icon(painterResource(Res.drawable.ic_search), contentDescription = "Search")
                        }
                        if (!usePullToRefresh) {
                            IconButton(onClick = viewModel::refresh, enabled = !state.loading) {
                                Icon(painterResource(Res.drawable.ic_refresh), contentDescription = "Refresh")
                            }
                        }
                        AccountMenuButton()
                    },
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { onCreateNote(state.newNoteCategory) }) {
                Icon(painterResource(Res.drawable.ic_add), null)
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (state.loading && !usePullToRefresh) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp)) }
            if (usePullToRefresh) {
                PullToRefreshBox(
                    isRefreshing = state.loading,
                    onRefresh = viewModel::refresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    NoteGrid(state, listState, viewModel, onOpenNote)
                }
            } else {
                NoteGrid(state, listState, viewModel, onOpenNote)
            }
        }
    }
}

/** The empty message is a list item so the list can still be pulled to refresh when there are no notes. */
@Composable
private fun NoteGrid(
    state: NoteListState,
    listState: LazyListState,
    viewModel: NoteListViewModel,
    onOpenNote: (String) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 10.dp)) {
        val columns = max(1, ((maxWidth + CardSpacing) / (CardMinWidth + CardSpacing)).toInt())
        val rows = remember(state.notes, columns) { state.notes.chunked(columns) }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(CardSpacing),
        ) {
            if (state.notes.isEmpty() && !state.loading && state.error == null) {
                item(key = "empty") {
                    Text(
                        when {
                            state.searchTerms.isNotEmpty() -> "No matching notes"
                            state.filter == NoteFilter.All -> "No notes yet"
                            else -> "No notes here"
                        },
                        modifier = Modifier.padding(6.dp),
                    )
                }
            }
            items(rows, key = { it.first().localId }) { row ->
                NoteCardRow(
                    row, columns, onOpenNote, viewModel::toggleFavorite,
                    searchTerms = state.searchTerms,
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun SearchTopBar(query: String, onQueryChange: (String) -> Unit, onClose: () -> Unit) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    TopAppBar(
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(painterResource(Res.drawable.ic_back), contentDescription = "Close search")
            }
        },
        title = {
            TextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search notes") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester).onDesktopEsc(onClose),
            )
        },
        actions = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(painterResource(Res.drawable.ic_close), contentDescription = "Clear search")
                }
            }
        },
    )
}

@Composable
private fun FolderDrawerContent(state: NoteListState, onSelect: (NoteFilter) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(vertical = 12.dp)) {
        item {
            Text(
                "NextNote",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 16.dp),
            )
        }
        item {
            DrawerEntry("All notes", Res.drawable.ic_notes, state.allCount, state.filter == NoteFilter.All) {
                onSelect(NoteFilter.All)
            }
        }
        item {
            DrawerEntry("Favorites", Res.drawable.ic_star, state.favoriteCount, state.filter == NoteFilter.Favorites) {
                onSelect(NoteFilter.Favorites)
            }
        }
        if (state.folders.isNotEmpty()) {
            item {
                HorizontalDivider(Modifier.padding(horizontal = 28.dp, vertical = 8.dp))
                Text(
                    "Folders",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp),
                )
            }
            items(state.folders, key = FolderItem::path) { folder ->
                val filter = NoteFilter.Folder(folder.path)
                DrawerEntry(
                    folder.name, Res.drawable.ic_folder, folder.count, state.filter == filter,
                    indent = (folder.depth * 16).dp,
                ) { onSelect(filter) }
            }
            if (state.uncategorizedCount > 0) {
                item {
                    DrawerEntry(
                        "Uncategorized", Res.drawable.ic_inbox, state.uncategorizedCount,
                        state.filter == NoteFilter.Uncategorized,
                    ) { onSelect(NoteFilter.Uncategorized) }
                }
            }
        }
        item {
            HorizontalDivider(Modifier.padding(horizontal = 28.dp, vertical = 8.dp))
            DrawerEntry("Trash", Res.drawable.ic_delete, count = null, state.filter == NoteFilter.Trash) {
                onSelect(NoteFilter.Trash)
            }
        }
    }
}

@Composable
private fun DrawerEntry(
    label: String,
    icon: DrawableResource,
    count: Int?,
    selected: Boolean,
    indent: Dp = 0.dp,
    onClick: () -> Unit,
) {
    NavigationDrawerItem(
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        icon = { Icon(painterResource(icon), contentDescription = null) },
        badge = { count?.let { Text(it.toString()) } },
        selected = selected,
        onClick = onClick,
        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding).padding(start = indent),
    )
}

/** One row of [columns] cards, all as tall as the tallest card in the row. */
@Composable
internal fun NoteCardRow(
    notes: List<LocalNote>,
    columns: Int,
    onOpenNote: (String) -> Unit,
    onFavChanged: (localId: String, favorite: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    searchTerms: List<String> = emptyList(),
) {
    Row(
        modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(CardSpacing),
    ) {
        notes.forEach { note ->
            key(note.localId) {
                NoteCard(
                    note,
                    preview = previewLines(note.content, searchTerms),
                    onClick = { onOpenNote(note.localId) },
                    modifier = Modifier.weight(1f).fillMaxHeight().testTag(note.localId),
                    onFavChanged = { onFavChanged(note.localId, it) },
                )
            }
        }
        repeat(columns - notes.size) { Spacer(Modifier.weight(1f)) }
    }
}

@OptIn(ExperimentalRichTextApi::class)
@Composable
private fun NoteCard(
    note: LocalNote,
    preview: String,
    onClick: () -> Unit,
    onFavChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier,
    ) {
        // rememberRichTextState has no keys, so key it to rebuild when the preview changes.
        val state = key(preview) { rememberRichTextState { setMarkdown(preview) } }
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(10.dp).weight(1f)) {
                Text(
                    note.title,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(Modifier.height(10.dp))
                RichText(state, color = LocalContentColor.current)
            }

            StarToggle(
                checked = note.favorite,
                onCheckedChanged = onFavChanged
            )
        }
    }
}
