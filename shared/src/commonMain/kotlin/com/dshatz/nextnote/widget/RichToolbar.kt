package com.dshatz.nextnote.widget

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.mohamedrejeb.richeditor.model.HeadingStyle
import com.mohamedrejeb.richeditor.model.RichTextState
import com.mohamedrejeb.richeditor.model.rememberRichTextState
import com.mohamedrejeb.richeditor.ui.material.RichText
import nextnote.shared.generated.resources.Res
import nextnote.shared.generated.resources.ic_bold
import nextnote.shared.generated.resources.ic_delete
import nextnote.shared.generated.resources.ic_down
import nextnote.shared.generated.resources.ic_italic
import nextnote.shared.generated.resources.ic_link
import nextnote.shared.generated.resources.ic_strikethrough
import nextnote.shared.generated.resources.ic_underline
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource


@Composable
internal fun RichToolbar(
    state: RichTextState
) {
    Row(
        Modifier.height(IntrinsicSize.Max).fillMaxWidth().horizontalScroll(rememberScrollState())
    ) {
        ToolbarButton(
            Res.drawable.ic_bold,
            checked = state.currentSpanStyle.fontWeight == FontWeight.Bold,
            onCheckedChange = {
                state.toggleSpanStyle(SpanStyle(fontWeight = FontWeight.Bold))
            }
        )
        ToolbarButton(
            Res.drawable.ic_italic,
            checked = state.currentSpanStyle.fontStyle == FontStyle.Italic,
            onCheckedChange = {
                state.toggleSpanStyle(SpanStyle(fontStyle = FontStyle.Italic))
            }
        )

        ToolbarButton(
            Res.drawable.ic_underline,
            checked = state.currentSpanStyle.textDecoration == TextDecoration.Underline,
            onCheckedChange = {
                state.toggleSpanStyle(SpanStyle(textDecoration = TextDecoration.Underline))
            }
        )

        ToolbarButton(
            Res.drawable.ic_strikethrough,
            checked = state.currentSpanStyle.textDecoration == TextDecoration.LineThrough,
            onCheckedChange = {
                state.toggleSpanStyle(SpanStyle(textDecoration = TextDecoration.LineThrough))
            }
        )

        HeadingPopup(state)

        var editLink by remember { mutableStateOf(false) }
        if (editLink) {
            LinkPopup(
                onDismissRequest = { editLink = false },
                currentText = state.selectedLinkText ?: state.toText(state.selection),
                currentUrl = state.selectedLinkUrl.orEmpty(),
                // The library can't replace an existing link's text, only its URL.
                textEditable = !state.isLink,
                onDone = { text, url ->
                    when {
                        url.isBlank() || text.isEmpty() -> Unit
                        state.isLink -> state.updateLink(url)
                        // Selected text unchanged: link it in place, keeping its formatting.
                        state.toText(state.selection) == text -> state.addLinkToSelection(url)
                        // Nothing selected (no-op removal) or text edited: insert a new link.
                        else -> {
                            state.removeSelectedText()
                            state.addLink(text, url)
                        }
                    }
                },
                onDelete = state::removeLink
            )
        }
        ToolbarButton(
            Res.drawable.ic_link,
            checked = state.isLink,
            onCheckedChange = { editLink = true }
        )
    }
}

@Composable
private fun LinkPopup(
    onDismissRequest: () -> Unit,
    currentText: String,
    currentUrl: String,
    textEditable: Boolean,
    onDone: (String, String) -> Unit,
    onDelete: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
    ) {
        Card {
            Column(
                Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                var text by remember(currentText) { mutableStateOf(currentText) }
                var url by remember(currentUrl) { mutableStateOf(currentUrl) }
                Text("Edit link", style = MaterialTheme.typography.headlineMedium)

                val focusText = remember { FocusRequester() }
                val focusUrl = remember { FocusRequester() }
                LaunchedEffect(Unit) {
                    if (text.isEmpty()) {
                        focusText.requestFocus()
                    } else {
                        focusUrl.requestFocus()
                    }
                }
                OutlinedTextField(
                    text,
                    onValueChange = { text = it },
                    readOnly = !textEditable,
                    maxLines = 1,
                    keyboardActions = KeyboardActions(onDone = {
                        onDone(text, url)
                        onDismissRequest()
                    }),
                    modifier = Modifier.onDesktopEnter(onEnter = {
                        onDone(text, url)
                        onDismissRequest()
                    }).focusRequester(focusText),
                    label = {
                        Text("Text")
                    }
                )

                OutlinedTextField(
                    url,
                    onValueChange = { url = it },
                    maxLines = 1,
                    label = {
                        Text("Target")
                    },
                    trailingIcon = {
                        Icon(painterResource(Res.drawable.ic_link), null)
                    },
                    keyboardActions = KeyboardActions(onDone = {
                        onDone(text, url)
                        onDismissRequest()
                    }),
                    modifier = Modifier.onDesktopEnter(onEnter = {
                        onDone(text, url)
                        onDismissRequest()
                    }).focusRequester(focusUrl)
                )

                Row {
                    TextButton(
                        onClick = {
                            onDone(text, url)
                            onDismissRequest()
                        }
                    ) {
                        Text("Ok")
                    }
                    IconButton(
                        onClick = {
                            onDelete()
                            onDismissRequest()
                        }
                    ) {
                        Icon(painterResource(Res.drawable.ic_delete), null)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HeadingPopup(
    state: RichTextState
) {
    var chooseHeading by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = chooseHeading,
        onExpandedChange = { chooseHeading = it },
    ) {
        TextButton(onClick = {
            chooseHeading = !chooseHeading
        }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    state.currentHeadingStyle.name,
                )
                Icon(painterResource(Res.drawable.ic_down), null)
            }
        }
        ExposedDropdownMenu(
            chooseHeading,
            onDismissRequest = { chooseHeading = false },
        ) {
            HeadingStyle.entries.forEach {
                DropdownMenuItem(
                    text = {
                        val text = rememberRichTextState {
                            setHeadingStyle(it)
                            setText(it.name)
                        }
                        RichText(text)
                    },
                    onClick = {
                        state.setHeadingStyle(it)
                        chooseHeading = false
                    },
                )
            }
        }
    }
}


@Composable
private fun ToolbarButton(
    icon: DrawableResource,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    FilledIconToggleButton(
        // Don't let the button take focus, otherwise the editor loses focus
        // (and selection/keyboard) every time a style button is tapped.
        modifier = Modifier.focusProperties { canFocus = false },
        onCheckedChange =  onCheckedChange,
        checked = checked,
    ) {
        Icon(painterResource(icon), null)
    }
}