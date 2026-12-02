package com.rgeovany.budgetapp.ui.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.rgeovany.budgetapp.data.local.entity.CategoryEntity
import com.rgeovany.budgetapp.util.centsToCurrencyString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(viewModel: CategoriesViewModel = hiltViewModel()) {
    val rows by viewModel.rows.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var budgetDialogFor by remember { mutableStateOf<CategoryEntity?>(null) }
    var deleteConfirmFor by remember { mutableStateOf<CategoryEntity?>(null) }
    var renameDialogFor by remember { mutableStateOf<CategoryEntity?>(null) }
    var mergeDialogFor by remember { mutableStateOf<CategoryEntity?>(null) }
    var menuOpenFor by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Categories") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Add category")
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(rows, key = { it.category.id }) { row ->
                Card {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(row.category.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                row.budgetLimitCents?.let { "Budget: ${it.centsToCurrencyString()}/mo" }
                                    ?: "No budget set",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row {
                            IconButton(onClick = { menuOpenFor = row.category.id }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "Category options")
                            }
                            DropdownMenu(
                                expanded = menuOpenFor == row.category.id,
                                onDismissRequest = { menuOpenFor = null },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Rename") },
                                    onClick = {
                                        renameDialogFor = row.category
                                        menuOpenFor = null
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Set budget") },
                                    onClick = {
                                        budgetDialogFor = row.category
                                        menuOpenFor = null
                                    },
                                )
                                if (rows.size > 1) {
                                    DropdownMenuItem(
                                        text = { Text("Merge into...") },
                                        onClick = {
                                            mergeDialogFor = row.category
                                            menuOpenFor = null
                                        },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Delete") },
                                    onClick = {
                                        deleteConfirmFor = row.category
                                        menuOpenFor = null
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddCategoryDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, isIncome ->
                viewModel.addCategory(name, isIncome)
                showAddDialog = false
            },
        )
    }

    budgetDialogFor?.let { category ->
        SetBudgetDialog(
            categoryName = category.name,
            onDismiss = { budgetDialogFor = null },
            onConfirm = { amountText ->
                val error = viewModel.setBudget(category.id, amountText)
                if (error == null) budgetDialogFor = null
                error
            },
            onClear = {
                viewModel.clearBudget(category.id)
                budgetDialogFor = null
            },
        )
    }

    deleteConfirmFor?.let { category ->
        AlertDialog(
            onDismissRequest = { deleteConfirmFor = null },
            title = { Text("Delete ${category.name}?") },
            text = { Text("Transactions in this category will become uncategorized. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteCategory(category.id)
                    deleteConfirmFor = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteConfirmFor = null }) { Text("Cancel") } },
        )
    }

    renameDialogFor?.let { category ->
        RenameCategoryDialog(
            initialName = category.name,
            onDismiss = { renameDialogFor = null },
            onConfirm = { name ->
                val error = viewModel.renameCategory(category.id, name)
                if (error == null) renameDialogFor = null
                error
            },
        )
    }

    mergeDialogFor?.let { category ->
        MergeCategoryDialog(
            category = category,
            otherCategories = rows.map { it.category }.filter { it.id != category.id },
            onDismiss = { mergeDialogFor = null },
            onConfirm = { intoId ->
                viewModel.mergeCategory(category.id, intoId)
                mergeDialogFor = null
            },
        )
    }
}

@Composable
private fun RenameCategoryDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> String?,
) {
    var name by remember { mutableStateOf(initialName) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename category") },
        text = {
            Column {
                TextField(value = name, onValueChange = { name = it }, label = { Text("Name") })
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = { error = onConfirm(name) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun MergeCategoryDialog(
    category: CategoryEntity,
    otherCategories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Merge ${category.name} into...") },
        text = {
            Column {
                Text(
                    "All of ${category.name}'s transactions and budgets move to the category you pick, " +
                        "and ${category.name} is deleted. This can't be undone.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (otherCategories.isEmpty()) {
                    Text(
                        "No other categories to merge into.",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                otherCategories.forEach { target ->
                    TextButton(onClick = { onConfirm(target.id) }) { Text(target.name) }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun AddCategoryDialog(onDismiss: () -> Unit, onConfirm: (String, Boolean) -> Unit) {
    var name by remember { mutableStateOf("") }
    var isIncome by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TextField(value = name, onValueChange = { name = it }, label = { Text("Name") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !isIncome, onClick = { isIncome = false }, label = { Text("Expense") })
                    FilterChip(selected = isIncome, onClick = { isIncome = true }, label = { Text("Income") })
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(name, isIncome) }) { Text("Add") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun SetBudgetDialog(
    categoryName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> String?,
    onClear: () -> Unit,
) {
    var amount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Budget for $categoryName") },
        text = {
            Column {
                TextField(value = amount, onValueChange = { amount = it }, label = { Text("Monthly limit") })
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = { error = onConfirm(amount) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onClear) { Text("Clear budget") }
        },
    )
}
