package com.rgeovany.budgetapp.ui.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rgeovany.budgetapp.data.local.entity.CategoryEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(
    onDone: () -> Unit,
    viewModel: AddTransactionViewModel = hiltViewModel(),
) {
    val categories by viewModel.categories.collectAsState()
    val loaded by viewModel.loadedTransaction.collectAsState()
    val matchingCount by viewModel.matchingCount.collectAsState()

    var amount by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }
    var matchText by remember { mutableStateOf("") }
    var isExpense by remember { mutableStateOf(true) }
    var selectedCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    // Seed the form once the transaction being edited has loaded.
    LaunchedEffect(loaded, categories) {
        val txn = loaded ?: return@LaunchedEffect
        amount = (kotlin.math.abs(txn.amountCents) / 100.0).toString()
        description = txn.description
        nickname = txn.nickname ?: ""
        matchText = txn.matchText
        isExpense = txn.amountCents > 0
        selectedCategory = categories.find { it.id == txn.categoryId }
    }

    val isPlaidTransaction = viewModel.isEditMode && loaded?.isManual == false
    val stillLoadingEdit = viewModel.isEditMode && loaded == null

    Scaffold(
        topBar = { TopAppBar(title = { Text(if (viewModel.isEditMode) "Edit transaction" else "Add transaction") }) },
    ) { padding ->
        if (stillLoadingEdit) return@Scaffold

        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (isPlaidTransaction) {
                Text(
                    "This transaction came from your bank — only its category and nickname can be changed here.",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (isPlaidTransaction) {
                TextField(
                    value = matchText,
                    onValueChange = {
                        matchText = it
                        viewModel.onMatchTextChanged(it)
                    },
                    label = { Text("Match text") },
                    placeholder = { Text("e.g. steam, amazon") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    when {
                        matchText.isBlank() -> "Any bank name or description containing this text will match."
                        matchingCount == null -> "Checking…"
                        else -> "Matches $matchingCount transaction${if (matchingCount == 1) "" else "s"} right now."
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                TextField(
                    value = nickname,
                    onValueChange = { nickname = it },
                    label = { Text("Nickname (shown in lists instead of the name below)") },
                    placeholder = { Text("e.g. Steam, Gas") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "The category and nickname below apply to every matching transaction, now and in the future " +
                        "(e.g. \"amazon\" catches every Amazon descriptor variant). Different abbreviations for the " +
                        "same merchant (like \"AMZN\" vs \"AMAZON\") need their own separate match text. " +
                        "The original name below is unchanged and still visible here anytime.",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = isExpense,
                    onClick = { isExpense = true },
                    enabled = !isPlaidTransaction,
                    label = { Text("Expense") },
                )
                FilterChip(
                    selected = !isExpense,
                    onClick = { isExpense = false },
                    enabled = !isPlaidTransaction,
                    label = { Text("Income") },
                )
            }

            TextField(
                value = amount,
                onValueChange = { amount = it },
                label = { Text("Amount") },
                enabled = !isPlaidTransaction,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )

            TextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(if (isPlaidTransaction) "Original name from your bank" else "Description") },
                enabled = !isPlaidTransaction,
                modifier = Modifier.fillMaxWidth(),
            )

            ExposedDropdownMenuBox(
                expanded = categoryMenuExpanded,
                onExpandedChange = { categoryMenuExpanded = it },
            ) {
                TextField(
                    value = selectedCategory?.name ?: "Uncategorized",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Category") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuExpanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryEditable, enabled = true)
                        .fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = categoryMenuExpanded,
                    onDismissRequest = { categoryMenuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Uncategorized") },
                        onClick = {
                            selectedCategory = null
                            categoryMenuExpanded = false
                        },
                    )
                    categories.forEach { category ->
                        DropdownMenuItem(
                            text = { Text(category.name) },
                            onClick = {
                                selectedCategory = category
                                categoryMenuExpanded = false
                            },
                        )
                    }
                }
            }

            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Button(
                onClick = {
                    error = viewModel.submit(amount, description, selectedCategory?.id, isExpense, matchText, nickname, onDone)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Save")
            }
        }
    }
}
