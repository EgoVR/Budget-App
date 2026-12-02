package com.rgeovany.budgetapp.ui.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rgeovany.budgetapp.data.local.dao.CategoryBudgetProgress
import com.rgeovany.budgetapp.data.local.dao.TransactionWithCategory
import com.rgeovany.budgetapp.data.local.entity.AccountEntity
import com.rgeovany.budgetapp.util.centsToCurrencyString
import com.rgeovany.budgetapp.util.displayName
import com.rgeovany.budgetapp.util.toCurrencyString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onAddTransaction: () -> Unit,
    onManageCategories: () -> Unit,
    onLinkAccount: () -> Unit,
    onSettings: () -> Unit,
    onManageAccounts: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
    listState: LazyListState = rememberLazyListState(),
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
            state = listState,
            modifier = Modifier
                .padding(padding)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            item { MonthSummaryRow(state) }

            if (state.insights.isNotEmpty()) {
                item { SectionHeader(icon = Icons.Filled.Insights, title = "Insights") }
                items(state.insights) { insight ->
                    InsightCard(insight)
                }
            }

            if (state.accounts.isNotEmpty()) {
                item {
                    SectionHeader(icon = Icons.Filled.Wallet, title = "Accounts", onManageClick = onManageAccounts)
                }
                items(state.accounts, key = { it.id }) { account ->
                    AccountBalanceRow(account)
                }
            }

            if (state.budgetProgress.isNotEmpty()) {
                item { SectionHeader(icon = Icons.Filled.PieChart, title = "Category budgets") }
                items(state.budgetProgress, key = { it.categoryId }) { progress ->
                    BudgetProgressCard(progress)
                }
            }

            item { SectionHeader(icon = Icons.Filled.Receipt, title = "Recent transactions") }
            if (state.recentTransactions.isEmpty()) {
                item {
                    Text(
                        "Nothing yet — add a transaction or link a bank account to get started.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(state.recentTransactions, key = { it.id }) { txn ->
                TransactionRow(txn)
            }
        }
    }
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String, onManageClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }
        if (onManageClick != null) {
            Text(
                "Manage",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable(onClick = onManageClick)
                    .padding(4.dp),
            )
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
    ElevatedCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(
                amountCents.centsToCurrencyString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun InsightCard(message: String) {
    ElevatedCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Insights, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Text(message, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun AccountBalanceRow(account: AccountEntity) {
    ElevatedCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(account.name, style = MaterialTheme.typography.bodyLarge)
                Text(
                    account.type.replaceFirstChar(Char::uppercase),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(account.currentBalance.toCurrencyString(), fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun BudgetProgressCard(progress: CategoryBudgetProgress) {
    val fraction = if (progress.limitCents == 0L) 0f else (progress.spentCents.toFloat() / progress.limitCents).coerceIn(0f, 1f)
    val overBudget = progress.spentCents > progress.limitCents

    ElevatedCard {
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
    ElevatedCard {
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
            val isExpense = txn.amountCents > 0
            Text(
                (if (isExpense) txn.amountCents else -txn.amountCents).centsToCurrencyString(),
                color = if (isExpense) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
