package com.rgeovany.budgetapp.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rgeovany.budgetapp.data.local.dao.CategoryBudgetProgress
import com.rgeovany.budgetapp.data.local.dao.TransactionWithCategory
import com.rgeovany.budgetapp.util.centsToCurrencyString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onAddTransaction: () -> Unit,
    onManageCategories: () -> Unit,
    onLinkAccount: () -> Unit,
    onSettings: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val isBankLinked by viewModel.isBankLinked.collectAsState()

    LaunchedEffect(Unit) { viewModel.refreshLinkStatus() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Dashboard") },
                actions = {
                    if (isBankLinked) {
                        IconButton(onClick = viewModel::syncNow, enabled = !isSyncing) {
                            if (isSyncing) {
                                CircularProgressIndicator(modifier = Modifier.padding(4.dp))
                            } else {
                                Icon(Icons.Filled.Sync, contentDescription = "Sync transactions")
                            }
                        }
                    } else {
                        IconButton(onClick = onLinkAccount) {
                            Icon(Icons.Filled.AccountBalance, contentDescription = "Link bank account")
                        }
                    }
                    IconButton(onClick = onManageCategories) {
                        Icon(Icons.Filled.Category, contentDescription = "Manage categories")
                    }
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddTransaction) {
                Icon(Icons.Filled.Add, contentDescription = "Add transaction")
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item { MonthSummaryRow(state) }

            if (state.budgetProgress.isNotEmpty()) {
                item { Text("Category budgets", style = MaterialTheme.typography.titleLarge) }
                items(state.budgetProgress, key = { it.categoryId }) { progress ->
                    BudgetProgressCard(progress)
                }
            }

            item { Text("Recent transactions", style = MaterialTheme.typography.titleLarge) }
            items(state.recentTransactions, key = { it.id }) { txn ->
                TransactionRow(txn)
            }
        }
    }
}

@Composable
private fun MonthSummaryRow(state: DashboardUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SummaryCard(
            label = "Income",
            amountCents = state.totals.incomeCents,
            modifier = Modifier.weight(1f),
        )
        SummaryCard(
            label = "Expenses",
            amountCents = state.totals.expenseCents,
            modifier = Modifier.weight(1f),
        )
        SummaryCard(
            label = "Net",
            amountCents = state.totals.netCents,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SummaryCard(label: String, amountCents: Long, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(
                amountCents.centsToCurrencyString(),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun BudgetProgressCard(progress: CategoryBudgetProgress) {
    val fraction = if (progress.limitCents == 0L) 0f else (progress.spentCents.toFloat() / progress.limitCents).coerceIn(0f, 1f)
    val overBudget = progress.spentCents > progress.limitCents

    Card(colors = CardDefaults.cardColors()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(progress.categoryName, style = MaterialTheme.typography.bodyLarge)
                Text(
                    "${progress.spentCents.centsToCurrencyString()} / ${progress.limitCents.centsToCurrencyString()}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (overBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                )
            }
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                color = if (overBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun TransactionRow(txn: TransactionWithCategory) {
    Card {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(txn.merchantName ?: txn.description, style = MaterialTheme.typography.bodyLarge)
                Text(
                    txn.categoryName ?: "Uncategorized",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val isExpense = txn.amountCents > 0
            Text(
                (if (isExpense) txn.amountCents else -txn.amountCents).centsToCurrencyString(),
                color = if (isExpense) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
        }
    }
}
