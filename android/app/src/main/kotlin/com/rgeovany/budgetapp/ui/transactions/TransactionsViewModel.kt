package com.rgeovany.budgetapp.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rgeovany.budgetapp.data.local.dao.TransactionWithCategory
import com.rgeovany.budgetapp.data.local.entity.CategoryEntity
import com.rgeovany.budgetapp.data.repository.BudgetRepository
import com.rgeovany.budgetapp.util.displayName
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

enum class DateRangeFilter(val label: String) {
    ALL("All time"),
    THIS_MONTH("This month"),
    LAST_3_MONTHS("Last 3 months"),
    THIS_YEAR("This year"),
}

data class TransactionsUiState(
    val transactions: List<TransactionWithCategory> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val searchQuery: String = "",
    val categoryFilter: Long? = null,
    val dateRangeFilter: DateRangeFilter = DateRangeFilter.ALL,
)

@HiltViewModel
class TransactionsViewModel @Inject constructor(
    private val repository: BudgetRepository,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val categoryFilter = MutableStateFlow<Long?>(null)
    private val dateRangeFilter = MutableStateFlow(DateRangeFilter.ALL)

    val uiState: StateFlow<TransactionsUiState> = combine(
        repository.observeAllTransactions(),
        repository.observeCategories(),
        searchQuery,
        categoryFilter,
        dateRangeFilter,
    ) { transactions, categories, query, filterCategoryId, dateFilter ->
        val sinceMillis = sinceMillisFor(dateFilter)
        val filtered = transactions.filter { txn ->
            val matchesQuery = query.isBlank() ||
                txn.displayName.contains(query, ignoreCase = true) ||
                txn.description.contains(query, ignoreCase = true)
            val matchesCategory = filterCategoryId == null ||
                (filterCategoryId == UNCATEGORIZED_FILTER_ID && txn.categoryName == null) ||
                categories.find { it.id == filterCategoryId }?.name == txn.categoryName
            val matchesDate = sinceMillis == null || txn.date >= sinceMillis
            matchesQuery && matchesCategory && matchesDate
        }
        TransactionsUiState(
            transactions = filtered,
            categories = categories,
            searchQuery = query,
            categoryFilter = filterCategoryId,
            dateRangeFilter = dateFilter,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransactionsUiState())

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    /** Pass [UNCATEGORIZED_FILTER_ID] for "Uncategorized", null for "All". */
    fun setCategoryFilter(categoryId: Long?) {
        categoryFilter.value = categoryId
    }

    fun setDateRangeFilter(filter: DateRangeFilter) {
        dateRangeFilter.value = filter
    }

    fun delete(id: String) {
        viewModelScope.launch { repository.deleteTransaction(id) }
    }

    private fun sinceMillisFor(filter: DateRangeFilter): Long? {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val since = when (filter) {
            DateRangeFilter.ALL -> return null
            DateRangeFilter.THIS_MONTH -> today.withDayOfMonth(1)
            DateRangeFilter.LAST_3_MONTHS -> today.minusMonths(3)
            DateRangeFilter.THIS_YEAR -> today.withDayOfYear(1)
        }
        return since.atStartOfDay(zone).toInstant().toEpochMilli()
    }

    companion object {
        const val UNCATEGORIZED_FILTER_ID = -1L
    }
}
