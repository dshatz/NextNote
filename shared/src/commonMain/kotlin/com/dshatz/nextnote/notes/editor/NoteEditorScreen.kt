@file:OptIn(ExperimentalRichTextApi::class)

package com.dshatz.nextnote.notes.editor

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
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
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.dshatz.nextnote.widget.RichToolbar
import com.dshatz.nextnote.widget.onDesktopEnter
import com.dshatz.nextnote.widget.onDesktopEsc
import com.mohamedrejeb.richeditor.annotation.ExperimentalRichTextApi
import com.mohamedrejeb.richeditor.model.RichTextFeature
import com.mohamedrejeb.richeditor.model.rememberRichTextState
import com.mohamedrejeb.richeditor.ui.material3.OutlinedRichTextEditor
import com.mohamedrejeb.richeditor.ui.material3.RichText
import com.mohamedrejeb.richeditor.ui.material3.RichTextEditor
import nextnote.shared.generated.resources.Res
import nextnote.shared.generated.resources.ic_back
import nextnote.shared.generated.resources.ic_check
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import com.dshatz.nextnote.navigation.NoteEditorRoute
import com.dshatz.nextnote.widget.StarToggle
import com.mohamedrejeb.richeditor.ui.material3.RichTextEditorDefaults
import nextnote.shared.generated.resources.ic_delete

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NoteEditorScreen(
    route: NoteEditorRoute,
    onFinished: () -> Unit,
    viewModel: NoteEditorViewModel = koinViewModel { parametersOf(route) },
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(state.finished) { if (state.finished) onFinished() }

    Scaffold(
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.add(WindowInsets.ime),
        topBar = {
            TopAppBar(
                title = {
                    TitleEditor(state.title, onApply = viewModel::onTitleChange)
                },
                navigationIcon = {
                    IconButton(onClick = onFinished) {
                        Icon(painterResource(Res.drawable.ic_back), null)
                    }
                },
                actions = {
                    StarToggle(
                        checked = state.favorite,
                        onCheckedChanged = viewModel::onFavoriteChange
                    )
                    if (viewModel.isExisting) {
                        IconButton(onClick = viewModel::delete) {
                            Icon(painterResource(Res.drawable.ic_delete), null)
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            val contents = rememberRichTextState {
                config.headingTypingShortcutsEnabled = true
                config.inlineTypingShortcutsEnabled = true
            }
            if (state.loaded) {
                // Fill the editor once, then report every change. The markdown is compared with what the editor
                // produces right after loading, because the round trip may normalize it and that is not an edit.
                LaunchedEffect(Unit) {
                    contents.setMarkdown(state.content)
                    snapshotFlow { contents.annotatedString }
                        .map { contents.toMarkdown() }
                        .distinctUntilChanged()
                        .drop(1)
                        .collect(viewModel::onContentChange)
                }
            }
            OutlinedRichTextEditor(
                contents,
                modifier = Modifier.fillMaxWidth().weight(1f),
                colors = RichTextEditorDefaults.outlinedRichTextEditorColors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent
                )
            )
            RichToolbar(contents)
        }
    }
}

@Composable
private fun TitleEditor(title: String, onApply: (String) -> Unit) {
    var editing by remember { mutableStateOf(false) }
    var newValue by remember(title) {
        val value = if (title.isEmpty()) {
            TextFieldValue("")
        } else {
            TextFieldValue(title, selection = TextRange(0, title.length))
        }
        mutableStateOf(value)
    }
    AnimatedContent(editing) { edit ->
        if (edit) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                fun apply() {
                    onApply(newValue.text)
                    editing = false
                }
                val focusRequester = remember { FocusRequester() }
                LaunchedEffect(Unit) {
                    focusRequester.requestFocus()
                }
                OutlinedTextField(
                    value = newValue,
                    onValueChange = {
                        newValue = it
                    },
                    modifier = Modifier.weight(1f)
                        .focusRequester(focusRequester)
                        .onDesktopEsc(onEsc = {
                            editing = false
                        })
                        .onDesktopEnter(onEnter = {
                            apply()
                        }),
                    singleLine = true,
                    keyboardActions = KeyboardActions(onDone = {
                        apply()
                    }),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent)
                )
                IconButton(
                    onClick = {
                        apply()
                    }
                ) {
                    Icon(painterResource(Res.drawable.ic_check), null)
                }
            }
        } else {
            Text(
                title.takeUnless { it.isBlank() } ?: "Untitled",
                modifier = Modifier.fillMaxWidth().clickable(onClick = {
                    editing = true
                })
            )
        }
    }
}

