package com.rgeovany.budgetapp.ui.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rgeovany.budgetapp.data.local.entity.AccountEntity
import com.rgeovany.budgetapp.util.toCurrencyString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsScreen(viewModel: AccountsViewModel = hiltViewModel()) {
    val accounts by viewModel.accounts.collectAsState()
    var deleteConfirmFor by remember { mutableStateOf<AccountEntity?>(null) }

    Scaffold(topBar = { TopAppBar(title = { Text("Accounts") }) }) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(accounts, key = { it.id }) { account ->
                AccountRow(
                    account = account,
                    onHiddenChange = { hidden -> viewModel.setHidden(account.id, hidden) },
                    onDelete = { deleteConfirmFor = account },
                )
            }
        }
    }

    deleteConfirmFor?.let { account ->
        AlertDialog(
            onDismissRequest = { deleteConfirmFor = null },
            title = { Text("Delete ${account.name}?") },
            text = {
                Text(
                    "This permanently removes the account and every transaction synced under it. " +
                        "Useful for cleaning up a duplicate from relinking the same bank twice. This can't be undone.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteAccount(account.id)
                    deleteConfirmFor = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteConfirmFor = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun AccountRow(account: AccountEntity, onHiddenChange: (Boolean) -> Unit, onDelete: () -> Unit) {
    Card {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    account.name + (account.mask?.let { " ••$it" } ?: ""),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    "${account.type.replaceFirstChar(Char::uppercase)} · ${account.currentBalance.toCurrencyString()}" +
                        if (account.mask == null && !account.isManual) " · id …${account.id.takeLast(4)}" else "",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!account.isManual) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = !account.isHidden, onCheckedChange = { visible -> onHiddenChange(!visible) })
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete account")
                    }
                }
            }
        }
    }
}
