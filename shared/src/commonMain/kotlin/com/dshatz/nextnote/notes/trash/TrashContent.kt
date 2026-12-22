package com.dshatz.nextnote.notes.trash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dshatz.nextcloud.notes.TrashedNote
import com.dshatz.nextnote.account.AccountMenuButton
import nextnote.shared.generated.resources.Res
import nextnote.shared.generated.resources.ic_delete
import nextnote.shared.generated.resources.ic_menu
import nextnote.shared.generated.resources.ic_refresh
import nextnote.shared.generated.resources.ic_restore
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel

/** Trashed notes with restore and permanent delete. Reloads from the server each time it is shown. */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun TrashContent(
    onOpenDrawer: (() -> Unit)?,
    viewModel: TrashViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    var confirmDelete by remember { mutableStateOf<TrashedNote?>(null) }

    LaunchedEffect(viewModel) { viewModel.refresh() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Trash") },
                navigationIcon = {
                    if (onOpenDrawer != null) {
                        IconButton(onClick = onOpenDrawer) {
                            Icon(painterResource(Res.drawable.ic_menu), contentDescription = "Folders")
                        }
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::refresh, enabled = !state.loading) {
                        Icon(painterResource(Res.drawable.ic_refresh), contentDescription = "Refresh")
                    }
                    AccountMenuButton()
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp)) }
            LazyColumn(
                contentPadding = PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (state.entries.isEmpty() && !state.loading && state.error == null) {
                    item(key = "empty") { Text("Trash is empty", modifier = Modifier.padding(6.dp)) }
                }
                items(state.entries, key = { it.note.item.id }) { entry ->
                    TrashCard(
                        entry,
                        enabled = !state.loading,
                        onRestore = { viewModel.restore(entry.note) },
                        onDelete = { confirmDelete = entry.note },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }

    confirmDelete?.let { note ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete permanently?") },
            text = { Text("\"${note.title}\" will be deleted from the server and cannot be restored.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deletePermanently(note)
                    confirmDelete = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun TrashCard(
    entry: TrashEntry,
    enabled: Boolean,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(entry.note.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(entry.note.category.ifEmpty { null }, entry.deleted).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onRestore, enabled = enabled) {
                Icon(painterResource(Res.drawable.ic_restore), contentDescription = "Restore")
            }
            IconButton(onClick = onDelete, enabled = enabled) {
                Icon(painterResource(Res.drawable.ic_delete), contentDescription = "Delete permanently")
            }
        }
    }
}
