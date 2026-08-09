package com.rgeovany.budgetapp.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rgeovany.budgetapp.data.local.dao.CategorySpendWithName
import com.rgeovany.budgetapp.data.local.dao.WeeklySpend
import com.rgeovany.budgetapp.data.repository.BudgetRepository
import com.rgeovany.budgetapp.util.currentMonthRange
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject

data class StatsUiState(
    val weeklyExpense: List<WeeklySpend> = emptyList(),
    val categorySpend: List<CategorySpendWithName> = emptyList(),
    val isLoading: Boolean = true,
)

@HiltViewModel
class StatsViewModel @Inject constructor(
    repository: BudgetRepository,
) : ViewModel() {

    val uiState = combine(
        repository.observeWeeklyExpense(eightWeeksAgoMillis()),
        repository.observeCategorySpendForRange(currentMonthRange()),
    ) { weekly, category ->
        StatsUiState(weeklyExpense = weekly, categorySpend = category, isLoading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())
}

private fun eightWeeksAgoMillis(): Long =
    java.time.Instant.now().minus(8 * 7, ChronoUnit.DAYS)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
