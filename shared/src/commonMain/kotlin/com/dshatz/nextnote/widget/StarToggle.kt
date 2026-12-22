package com.dshatz.nextnote.widget

import androidx.compose.animation.AnimatedContent
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import nextnote.shared.generated.resources.Res
import nextnote.shared.generated.resources.ic_star
import nextnote.shared.generated.resources.ic_star_filled
import org.jetbrains.compose.resources.painterResource


@Composable
internal fun StarToggle(
    checked: Boolean,
    onCheckedChanged: (Boolean) -> Unit
) {
    IconButton(
        onClick = {
            onCheckedChanged(!checked)
        }
    ) {
        AnimatedContent(checked) { fav ->
            if (fav) {
                Icon(painterResource(Res.drawable.ic_star_filled), null)
            } else {
                Icon(painterResource(Res.drawable.ic_star), null)
            }
        }
    }
}