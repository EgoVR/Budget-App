package com.rgeovany.budgetapp.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rgeovany.budgetapp.data.local.dao.CategorySpendWithName
import com.rgeovany.budgetapp.data.local.dao.MonthlyIncomeExpense
import com.rgeovany.budgetapp.data.local.dao.WeeklySpend
import com.rgeovany.budgetapp.data.repository.BudgetRepository
import com.rgeovany.budgetapp.util.currentMonthRange
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject

data class StatsUiState(
    val weeklyExpense: List<WeeklySpend> = emptyList(),
    val categorySpend: List<CategorySpendWithName> = emptyList(),
    val monthlyIncomeExpense: List<MonthlyIncomeExpense> = emptyList(),
    val isLoading: Boolean = true,
)

@HiltViewModel
class StatsViewModel @Inject constructor(
    repository: BudgetRepository,
) : ViewModel() {

    val uiState = combine(
        repository.observeWeeklyExpense(eightWeeksAgoMillis()),
        repository.observeCategorySpendForRange(currentMonthRange()),
        repository.observeMonthlyIncomeExpense(sixMonthsAgoMillis()),
    ) { weekly, category, monthly ->
        StatsUiState(weeklyExpense = weekly, categorySpend = category, monthlyIncomeExpense = monthly, isLoading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())
}

private fun eightWeeksAgoMillis(): Long = daysAgoMillis(8 * 7)

private fun sixMonthsAgoMillis(): Long = daysAgoMillis(6 * 30)

private fun daysAgoMillis(days: Long): Long =
    Instant.now().minus(days, ChronoUnit.DAYS)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
