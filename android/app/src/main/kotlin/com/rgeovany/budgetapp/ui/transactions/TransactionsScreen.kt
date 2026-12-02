package com.rgeovany.budgetapp.ui.transactions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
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
import com.rgeovany.budgetapp.data.local.dao.TransactionWithCategory
import com.rgeovany.budgetapp.util.centsToCurrencyString
import com.rgeovany.budgetapp.util.displayName

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    onAddTransaction: () -> Unit,
    onEditTransaction: (String) -> Unit,
    viewModel: TransactionsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    var deleteConfirmFor by remember { mutableStateOf<TransactionWithCategory?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Transactions") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddTransaction) {
                Icon(Icons.Filled.Add, contentDescription = "Add transaction")
            }
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            TextField(
                value = state.searchQuery,
                onValueChange = viewModel::setSearchQuery,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                label = { Text("Search") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(DateRangeFilter.entries.toList(), key = { it.name }) { range ->
                    FilterChip(
                        selected = state.dateRangeFilter == range,
                        onClick = { viewModel.setDateRangeFilter(range) },
                        label = { Text(range.label) },
                    )
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = state.categoryFilter == null,
                        onClick = { viewModel.setCategoryFilter(null) },
                        label = { Text("All") },
                    )
                }
                item {
                    FilterChip(
                        selected = state.categoryFilter == TransactionsViewModel.UNCATEGORIZED_FILTER_ID,
                        onClick = { viewModel.setCategoryFilter(TransactionsViewModel.UNCATEGORIZED_FILTER_ID) },
                        label = { Text("Uncategorized") },
                    )
                }
                items(state.categories, key = { it.id }) { category ->
                    FilterChip(
                        selected = state.categoryFilter == category.id,
                        onClick = { viewModel.setCategoryFilter(category.id) },
                        label = { Text(category.name) },
                    )
                }
            }

            if (state.transactions.isEmpty()) {
                Column(modifier = Modifier.padding(32.dp)) {
                    Text(
                        if (state.searchQuery.isBlank() && state.categoryFilter == null) {
                            "No transactions yet — add one with the + button."
                        } else {
                            "No transactions match your search/filter."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                return@Scaffold
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.transactions, key = { it.id }) { txn ->
                    TransactionListItem(
                        txn,
                        onClick = { onEditTransaction(txn.id) },
                        onDelete = { deleteConfirmFor = txn },
                    )
                }
            }
        }
    }

    deleteConfirmFor?.let { txn ->
        AlertDialog(
            onDismissRequest = { deleteConfirmFor = null },
            title = { Text("Delete this transaction?") },
            text = { Text(txn.displayName + " — this can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(txn.id)
                    deleteConfirmFor = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteConfirmFor = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun TransactionListItem(txn: TransactionWithCategory, onClick: () -> Unit, onDelete: () -> Unit) {
    Card(modifier = Modifier.clickable(onClick = onClick)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(txn.displayName, style = MaterialTheme.typography.bodyLarge)
                Text(
                    txn.categoryName ?: "Uncategorized",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val isExpense = txn.amountCents > 0
                Text(
                    (if (isExpense) txn.amountCents else -txn.amountCents).centsToCurrencyString(),
                    color = if (isExpense) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete")
                }
            }
        }
    }
}
