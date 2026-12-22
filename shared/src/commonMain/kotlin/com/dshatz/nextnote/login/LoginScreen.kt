package com.dshatz.nextnote.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun LoginScreen(viewModel: LoginViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsState()
    val uriHandler = LocalUriHandler.current
    val phase = state.phase

    LaunchedEffect(phase) {
        if (phase is LoginPhase.AwaitingApproval) runCatching { uriHandler.openUri(phase.loginUrl) }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("NextNote", style = MaterialTheme.typography.headlineLarge)
        OutlinedTextField(
            value = state.server,
            onValueChange = viewModel::onServerChange,
            label = { Text("Nextcloud server") },
            placeholder = { Text("cloud.example.com") },
            singleLine = true,
            enabled = phase !is LoginPhase.Starting && phase !is LoginPhase.AwaitingApproval,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )
        when (phase) {
            LoginPhase.Idle, is LoginPhase.Failed -> {
                if (phase is LoginPhase.Failed) {
                    Text(phase.message, color = MaterialTheme.colorScheme.error)
                }
                Button(
                    onClick = viewModel::login,
                    enabled = state.server.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Log in") }
            }
            LoginPhase.Starting -> CircularProgressIndicator()
            is LoginPhase.AwaitingApproval -> {
                CircularProgressIndicator()
                Text("Approve the login in your browser…")
                SelectionContainer { Text(phase.loginUrl, style = MaterialTheme.typography.bodySmall) }
                OutlinedButton(onClick = { runCatching { uriHandler.openUri(phase.loginUrl) } }) { Text("Open browser again") }
                OutlinedButton(onClick = viewModel::cancel) { Text("Cancel") }
            }
        }
    }
}
