package com.dshatz.nextnote.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Classic Nextcloud brand blue. */
public val NextcloudBlue: Color = Color(0xFF0082C9)

/** Nextcloud server's default primary color (apps/theming ThemingDefaults). */
public val NextcloudServerBlue: Color = Color(0xFF00679E)

// Material 3 "fidelity" scheme generated from NextcloudBlue (material-color-utilities, 2021 spec),
// with primary pinned to the exact brand blues so buttons read as Nextcloud rather than a tonal tint.
private val LightColors = lightColorScheme(
    primary = NextcloudServerBlue,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF007ABD),
    onPrimaryContainer = Color(0xFFFDFCFF),
    inversePrimary = Color(0xFF96CCFF),
    secondary = Color(0xFF43617D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFBEDDFE),
    onSecondaryContainer = Color(0xFF44627E),
    tertiary = Color(0xFF8B4C00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFAF6100),
    onTertiaryContainer = Color(0xFFFFFBFF),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    background = Color(0xFFF7F9FF),
    onBackground = Color(0xFF181C20),
    surface = Color(0xFFF7F9FF),
    onSurface = Color(0xFF181C20),
    surfaceVariant = Color(0xFFDBE3EE),
    onSurfaceVariant = Color(0xFF404851),
    surfaceTint = NextcloudServerBlue,
    inverseSurface = Color(0xFF2D3136),
    inverseOnSurface = Color(0xFFEEF1F7),
    outline = Color(0xFF707882),
    outlineVariant = Color(0xFFBFC7D2),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFF7F9FF),
    surfaceDim = Color(0xFFD7DAE0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F4FA),
    surfaceContainer = Color(0xFFEBEEF4),
    surfaceContainerHigh = Color(0xFFE5E8EF),
    surfaceContainerHighest = Color(0xFFE0E2E9),
)

// Same generated dark scheme, but with true black background/surface (AMOLED). Container tones are
// shifted one step darker so cards, menus and sheets still separate from the black background.
private val DarkColors = darkColorScheme(
    primary = NextcloudBlue,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF3297DF),
    onPrimaryContainer = Color(0xFF001222),
    inversePrimary = Color(0xFF00639A),
    secondary = Color(0xFFABCAEA),
    onSecondary = Color(0xFF11334D),
    secondaryContainer = Color(0xFF2D4C67),
    onSecondaryContainer = Color(0xFF9DBCDB),
    tertiary = Color(0xFFFFB77A),
    onTertiary = Color(0xFF4C2700),
    tertiaryContainer = Color(0xFFD37B1D),
    onTertiaryContainer = Color(0xFF1E0C00),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF000000),
    onBackground = Color(0xFFE0E2E9),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFE0E2E9),
    surfaceVariant = Color(0xFF404851),
    onSurfaceVariant = Color(0xFFBFC7D2),
    surfaceTint = NextcloudBlue,
    inverseSurface = Color(0xFFE0E2E9),
    inverseOnSurface = Color(0xFF2D3136),
    outline = Color(0xFF89919C),
    outlineVariant = Color(0xFF404851),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF262A2F),
    surfaceDim = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0A0F13),
    surfaceContainer = Color(0xFF101418),
    surfaceContainerHigh = Color(0xFF181C20),
    surfaceContainerHighest = Color(0xFF1C2025),
)

@Composable
public fun NextNoteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
