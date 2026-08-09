package com.rgeovany.budgetapp.ui.goals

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rgeovany.budgetapp.data.local.entity.SavingsGoalEntity
import com.rgeovany.budgetapp.util.centsToCurrencyString
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(viewModel: GoalsViewModel = hiltViewModel()) {
    val goals by viewModel.goals.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var progressDialogFor by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var deleteConfirmFor by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Savings Goals") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Add goal")
            }
        },
    ) { padding ->
        if (goals.isEmpty()) {
            Column(modifier = Modifier.padding(padding).padding(32.dp)) {
                Text("No savings goals yet — add one with the + button.", style = MaterialTheme.typography.bodyLarge)
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(goals, key = { it.id }) { goal ->
                GoalCard(
                    goal = goal,
                    onEditProgress = { progressDialogFor = goal },
                    onDelete = { deleteConfirmFor = goal },
                )
            }
        }
    }

    if (showAddDialog) {
        AddGoalDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, target, dateMillis ->
                val error = viewModel.addGoal(name, target, dateMillis)
                if (error == null) showAddDialog = false
                error
            },
        )
    }

    progressDialogFor?.let { goal ->
        UpdateProgressDialog(
            goal = goal,
            onDismiss = { progressDialogFor = null },
            onConfirm = { amountText ->
                val error = viewModel.updateSavedSoFar(goal, amountText)
                if (error == null) progressDialogFor = null
                error
            },
        )
    }

    deleteConfirmFor?.let { goal ->
        AlertDialog(
            onDismissRequest = { deleteConfirmFor = null },
            title = { Text("Delete \"${goal.name}\"?") },
            text = { Text("This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteGoal(goal.id)
                    deleteConfirmFor = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteConfirmFor = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun GoalCard(goal: SavingsGoalEntity, onEditProgress: () -> Unit, onDelete: () -> Unit) {
    val fraction = if (goal.targetCents == 0L) 0f else (goal.savedSoFarCents.toFloat() / goal.targetCents).coerceIn(0f, 1f)
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }

    Card {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(goal.name, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Target: ${dateFormat.format(Date(goal.targetDate))}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row {
                    IconButton(onClick = onEditProgress) {
                        Icon(Icons.Filled.Edit, contentDescription = "Update progress")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete goal")
                    }
                }
            }
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            )
            Text(
                "${goal.savedSoFarCents.centsToCurrencyString()} / ${goal.targetCents.centsToCurrencyString()}",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddGoalDialog(onDismiss: () -> Unit, onConfirm: (String, String, Long?) -> String?) {
    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()
    var error by remember { mutableStateOf<String?>(null) }
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New savings goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TextField(value = name, onValueChange = { name = it }, label = { Text("Name") })
                TextField(value = target, onValueChange = { target = it }, label = { Text("Target amount") })
                OutlinedButton(onClick = { showDatePicker = true }) {
                    Text(
                        datePickerState.selectedDateMillis?.let { "Target date: ${dateFormat.format(Date(it))}" }
                            ?: "Pick target date",
                    )
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = { error = onConfirm(name, target, datePickerState.selectedDateMillis) }) {
                Text("Add")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = { TextButton(onClick = { showDatePicker = false }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun UpdateProgressDialog(goal: SavingsGoalEntity, onDismiss: () -> Unit, onConfirm: (String) -> String?) {
    var amount by remember { mutableStateOf((goal.savedSoFarCents / 100.0).toString()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update progress: ${goal.name}") },
        text = {
            Column {
                TextField(value = amount, onValueChange = { amount = it }, label = { Text("Saved so far") })
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = { error = onConfirm(amount) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
