package com.dshatz.nextnote

import androidx.compose.ui.platform.UriHandler
import java.awt.Desktop
import java.net.URI

object SystemBrowser : UriHandler {

    override fun openUri(uri: String) {
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            Desktop.getDesktop().browse(URI(uri))
        } else {
            ProcessBuilder(openCommand(uri)).start()
        }
    }

    private fun openCommand(uri: String): List<String> {
        val os = System.getProperty("os.name").lowercase()
        return when {
            "mac" in os -> listOf("open", uri)
            "win" in os -> listOf("rundll32", "url.dll,FileProtocolHandler", uri)
            else -> listOf("xdg-open", uri)
        }
    }
}
