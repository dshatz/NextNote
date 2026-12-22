package com.dshatz.nextnote.widget

import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type


fun Modifier.onDesktopKey(
    keys: Set<Key>,
    onPress: () -> Unit
): Modifier = onPreviewKeyEvent { event ->
    if (event.type == KeyEventType.KeyDown && event.key in keys) {
        onPress()
        true
    } else {
        false
    }
}

fun Modifier.onDesktopEnter(onEnter: () -> Unit): Modifier =
    onDesktopKey(setOf(Key.Enter, Key.NumPadEnter), onPress = onEnter)

fun Modifier.onDesktopEsc(onEsc: () -> Unit): Modifier =
    onDesktopKey(setOf(Key.Escape), onPress = onEsc)