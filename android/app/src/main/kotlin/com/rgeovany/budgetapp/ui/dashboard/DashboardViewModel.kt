package com.rgeovany.budgetapp.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rgeovany.budgetapp.data.local.dao.CategoryBudgetProgress
import com.rgeovany.budgetapp.data.local.dao.TransactionWithCategory
import com.rgeovany.budgetapp.data.local.entity.AccountEntity
import com.rgeovany.budgetapp.data.repository.BudgetRepository
import com.rgeovany.budgetapp.data.repository.MonthTotals
import com.rgeovany.budgetapp.data.repository.PlaidSyncRepository
import com.rgeovany.budgetapp.notifications.SyncAlertsChecker
import com.rgeovany.budgetapp.util.currentMonthRange
import com.rgeovany.budgetapp.util.pacingMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val totals: MonthTotals = MonthTotals(0, 0),
    val budgetProgress: List<CategoryBudgetProgress> = emptyList(),
    val recentTransactions: List<TransactionWithCategory> = emptyList(),
    val accounts: List<AccountEntity> = emptyList(),
    val insights: List<String> = emptyList(),
    val isLoading: Boolean = true,
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    repository: BudgetRepository,
    private val plaidSyncRepository: PlaidSyncRepository,
    private val alertsChecker: SyncAlertsChecker,
) : ViewModel() {

    private val range = currentMonthRange()

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.observeMonthTotals(range),
        repository.observeBudgetProgress(range),
        repository.observeRecentTransactions(limit = 10),
        repository.observeAccounts(),
    ) { totals, budgetProgress, recent, accounts ->
        val insights = budgetProgress
            .mapNotNull { progress -> progress.pacingMessage()?.let { (progress.spentCents - progress.limitCents) to it } }
            .sortedByDescending { it.first }
            .take(3)
            .map { it.second }
        DashboardUiState(
            totals = totals,
            budgetProgress = budgetProgress,
            recentTransactions = recent,
            accounts = accounts.filter { !it.isHidden && !it.isManual },
            insights = insights,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(),
    )

    private val _isBankLinked = MutableStateFlow(plaidSyncRepository.isLinked)
    val isBankLinked: StateFlow<Boolean> = _isBankLinked

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing

    /** Re-checks link status, e.g. after returning from the Link Account screen. */
    fun refreshLinkStatus() {
        _isBankLinked.value = plaidSyncRepository.isLinked
    }

    fun syncNow() {
        if (!plaidSyncRepository.isLinked || _isSyncing.value) return
        _isSyncing.value = true
        viewModelScope.launch {
            runCatching {
                plaidSyncRepository.syncAccounts()
                val result = plaidSyncRepository.syncTransactions()
                alertsChecker.checkAfterSync(result.newlyAdded)
            }
            _isSyncing.value = false
        }
    }
}
