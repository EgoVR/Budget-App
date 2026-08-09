package com.rgeovany.budgetapp.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.core.cartesian.data.columnSeries
import com.rgeovany.budgetapp.data.local.dao.CategorySpendWithName
import com.rgeovany.budgetapp.data.local.dao.MonthlyIncomeExpense
import com.rgeovany.budgetapp.data.local.dao.WeeklySpend

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(viewModel: StatsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(topBar = { TopAppBar(title = { Text("Stats") }) }) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            item {
                Text("Weekly spending (last 8 weeks)", style = MaterialTheme.typography.titleLarge)
                WeeklyExpenseChart(state.weeklyExpense)
            }
            item {
                Text("Spending by category (this month)", style = MaterialTheme.typography.titleLarge)
                CategorySpendChart(state.categorySpend)
            }
            item {
                Text("Income vs. expenses (last 6 months)", style = MaterialTheme.typography.titleLarge)
                MonthlyIncomeExpenseChart(state.monthlyIncomeExpense)
            }
        }
    }
}

@Composable
private fun MonthlyIncomeExpenseChart(data: List<MonthlyIncomeExpense>) {
    if (data.isEmpty()) {
        Text("Not enough data yet", style = MaterialTheme.typography.bodyLarge)
        return
    }

    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(data) {
        modelProducer.runTransaction {
            columnSeries {
                series(data.map { it.incomeCents / 100.0 })
                series(data.map { it.expenseCents / 100.0 })
            }
        }
    }
    // "YYYY-MM" -> "MM" so the axis just shows the month number.
    val labels = remember(data) { data.mapIndexed { i, m -> i.toDouble() to m.monthKey.takeLast(2) }.toMap() }

    Text(
        "First bar of each pair: income · second: expenses",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    CartesianChartHost(
        chart = rememberCartesianChart(
            rememberColumnCartesianLayer(),
            startAxis = VerticalAxis.rememberStart(),
            bottomAxis = HorizontalAxis.rememberBottom(
                valueFormatter = CartesianValueFormatter { _, value, _ -> labels[value] ?: "" },
            ),
        ),
        modelProducer = modelProducer,
        modifier = Modifier.fillMaxWidth().height(200.dp),
    )
}

@Composable
private fun WeeklyExpenseChart(data: List<WeeklySpend>) {
    if (data.isEmpty()) {
        Text("Not enough data yet", style = MaterialTheme.typography.bodyLarge)
        return
    }

    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(data) {
        modelProducer.runTransaction {
            columnSeries { series(data.map { it.totalCents / 100.0 }) }
        }
    }
    // "YYYY-WW" -> "WW" so the axis just shows the week number.
    val labels = remember(data) { data.mapIndexed { i, w -> i.toDouble() to w.weekKey.takeLast(2) }.toMap() }

    CartesianChartHost(
        chart = rememberCartesianChart(
            rememberColumnCartesianLayer(),
            startAxis = VerticalAxis.rememberStart(),
            bottomAxis = HorizontalAxis.rememberBottom(
                valueFormatter = CartesianValueFormatter { _, value, _ -> labels[value] ?: "" },
            ),
        ),
        modelProducer = modelProducer,
        modifier = Modifier.fillMaxWidth().height(200.dp),
    )
}

@Composable
private fun CategorySpendChart(data: List<CategorySpendWithName>) {
    if (data.isEmpty()) {
        Text("No spending recorded this month yet", style = MaterialTheme.typography.bodyLarge)
        return
    }

    // Cap to the top few categories so labels stay legible.
    val topCategories = remember(data) { data.take(6) }
    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(topCategories) {
        modelProducer.runTransaction {
            columnSeries { series(topCategories.map { it.totalCents / 100.0 }) }
        }
    }
    val labels = remember(topCategories) {
        topCategories.mapIndexed { i, c -> i.toDouble() to c.categoryName.take(4) }.toMap()
    }

    CartesianChartHost(
        chart = rememberCartesianChart(
            rememberColumnCartesianLayer(),
            startAxis = VerticalAxis.rememberStart(),
            bottomAxis = HorizontalAxis.rememberBottom(
                valueFormatter = CartesianValueFormatter { _, value, _ -> labels[value] ?: "" },
            ),
        ),
        modelProducer = modelProducer,
        modifier = Modifier.fillMaxWidth().height(200.dp),
    )
}
