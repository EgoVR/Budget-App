package com.rgeovany.budgetapp.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rgeovany.budgetapp.data.local.ThemeMode

private val SYNC_INTERVAL_OPTIONS = listOf(1, 3, 6, 12, 24)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    var showUnlinkConfirm by remember { mutableStateOf(false) }

    Scaffold(topBar = { TopAppBar(title = { Text("Settings") }) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            SectionTitle("Theme")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.themeMode == mode,
                        onClick = { viewModel.setThemeMode(mode) },
                        label = { Text(mode.name.lowercase().replaceFirstChar(Char::uppercase)) },
                    )
                }
            }

            SectionTitle("Budget alerts")
            var thresholdSlider by remember(state.budgetAlertThresholdPercent) {
                mutableFloatStateOf(state.budgetAlertThresholdPercent.toFloat())
            }
            Text("Warn me at ${thresholdSlider.toInt()}% of a category budget")
            Slider(
                value = thresholdSlider,
                onValueChange = { thresholdSlider = it },
                onValueChangeFinished = { viewModel.setBudgetAlertThreshold(thresholdSlider.toInt()) },
                valueRange = 50f..95f,
                steps = 8,
            )
            Text(
                "You'll always be notified at 100% (over budget) regardless of this setting.",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SectionTitle("Background sync frequency")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SYNC_INTERVAL_OPTIONS.forEach { hours ->
                    FilterChip(
                        selected = state.syncIntervalHours == hours,
                        onClick = { viewModel.setSyncIntervalHours(hours) },
                        label = { Text(if (hours == 1) "1 hr" else "$hours hrs") },
                    )
                }
            }

            SectionTitle("Unusual transaction alerts")
            var thresholdText by remember(state.unusualTransactionThresholdCents) {
                mutableStateOf((state.unusualTransactionThresholdCents / 100.0).toString())
            }
            var thresholdError by remember { mutableStateOf<String?>(null) }
            Text("Notify me when a single synced transaction is at least:")
            TextField(
                value = thresholdText,
                onValueChange = { thresholdText = it },
                label = { Text("Amount") },
                supportingText = thresholdError?.let { { Text(it) } },
            )
            Button(onClick = { thresholdError = viewModel.setUnusualTransactionThresholdDollars(thresholdText) }) {
                Text("Save")
            }

            SectionTitle("Security")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Require biometric/PIN unlock on open")
                Switch(
                    checked = state.biometricLockEnabled,
                    onCheckedChange = viewModel::setBiometricLockEnabled,
                )
            }

            if (state.isBankLinked) {
                SectionTitle("Bank account")
                OutlinedButton(onClick = { showUnlinkConfirm = true }) {
                    Text("Unlink bank account")
                }
                Text(
                    "Stops future syncing. Already-synced transactions stay on your device.",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showUnlinkConfirm) {
        AlertDialog(
            onDismissRequest = { showUnlinkConfirm = false },
            title = { Text("Unlink bank account?") },
            text = { Text("You'll need to link again to resume automatic syncing. Already-synced data won't be deleted.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.unlinkBankAccount()
                    showUnlinkConfirm = false
                }) { Text("Unlink") }
            },
            dismissButton = { TextButton(onClick = { showUnlinkConfirm = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge)
}
