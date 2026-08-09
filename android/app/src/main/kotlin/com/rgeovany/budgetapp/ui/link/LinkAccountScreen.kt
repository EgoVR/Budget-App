package com.rgeovany.budgetapp.ui.link

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.plaid.link.OpenPlaidLink
import com.plaid.link.linkTokenConfiguration
import com.plaid.link.result.LinkExit
import com.plaid.link.result.LinkSuccess

/**
 * OpenPlaidLink is an ActivityResultContract<LinkTokenConfiguration, LinkResult>
 * (verified against the actual sdk-core 5.5.1 aar, not just docs) — it takes the
 * configuration directly, no separate Plaid.create()/session step needed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkAccountScreen(
    onDone: () -> Unit,
    viewModel: LinkAccountViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    val launcher = rememberLauncherForActivityResult(OpenPlaidLink()) { result ->
        when (result) {
            is LinkSuccess -> viewModel.onPublicToken(result.publicToken)
            is LinkExit -> viewModel.onLinkCancelledOrFailed(result.error?.displayMessage)
        }
    }

    LaunchedEffect(state) {
        val current = state
        if (current is LinkUiState.ReadyToOpen) {
            launcher.launch(linkTokenConfiguration { token = current.linkToken })
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Link a bank account") }) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            when (val current = state) {
                is LinkUiState.Idle -> {
                    Text(
                        "Securely connect your bank so transactions sync automatically. " +
                            "You'll be taken through Plaid's official linking flow — we never see your bank credentials.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Button(onClick = viewModel::startLink) { Text("Link my bank account") }
                }
                is LinkUiState.FetchingLinkToken, is LinkUiState.ExchangingToken -> {
                    CircularProgressIndicator()
                    Text(
                        if (current is LinkUiState.FetchingLinkToken) "Preparing secure link…" else "Finishing up…",
                    )
                }
                is LinkUiState.ReadyToOpen -> {
                    CircularProgressIndicator()
                    Text("Opening Plaid…")
                }
                is LinkUiState.Linked -> {
                    Text("Account linked! Synced ${current.transactionsSynced} transactions.", style = MaterialTheme.typography.titleLarge)
                    Button(onClick = onDone) { Text("Done") }
                }
                is LinkUiState.Error -> {
                    Text(current.message, color = MaterialTheme.colorScheme.error)
                    Button(onClick = viewModel::startLink) { Text("Try again") }
                }
            }
        }
    }
}
