package com.rgeovany.budgetapp.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rgeovany.budgetapp.data.local.dao.TransactionWithCategory
import com.rgeovany.budgetapp.data.local.entity.CategoryEntity
import com.rgeovany.budgetapp.data.repository.BudgetRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TransactionsUiState(
    val transactions: List<TransactionWithCategory> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val searchQuery: String = "",
    val categoryFilter: Long? = null,
)

@HiltViewModel
class TransactionsViewModel @Inject constructor(
    private val repository: BudgetRepository,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val categoryFilter = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<TransactionsUiState> = combine(
        repository.observeAllTransactions(),
        repository.observeCategories(),
        searchQuery,
        categoryFilter,
    ) { transactions, categories, query, filterCategoryId ->
        val filtered = transactions.filter { txn ->
            val matchesQuery = query.isBlank() ||
                (txn.merchantName ?: txn.description).contains(query, ignoreCase = true) ||
                txn.description.contains(query, ignoreCase = true)
            val matchesCategory = filterCategoryId == null ||
                (filterCategoryId == UNCATEGORIZED_FILTER_ID && txn.categoryName == null) ||
                categories.find { it.id == filterCategoryId }?.name == txn.categoryName
            matchesQuery && matchesCategory
        }
        TransactionsUiState(
            transactions = filtered,
            categories = categories,
            searchQuery = query,
            categoryFilter = filterCategoryId,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransactionsUiState())

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    /** Pass [UNCATEGORIZED_FILTER_ID] for "Uncategorized", null for "All". */
    fun setCategoryFilter(categoryId: Long?) {
        categoryFilter.value = categoryId
    }

    fun delete(id: String) {
        viewModelScope.launch { repository.deleteTransaction(id) }
    }

    companion object {
        const val UNCATEGORIZED_FILTER_ID = -1L
    }
}
