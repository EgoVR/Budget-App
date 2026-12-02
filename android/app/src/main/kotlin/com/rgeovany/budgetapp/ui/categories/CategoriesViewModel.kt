package com.rgeovany.budgetapp.ui.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rgeovany.budgetapp.data.local.entity.CategoryEntity
import com.rgeovany.budgetapp.data.repository.BudgetRepository
import com.rgeovany.budgetapp.util.currentMonthRange
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject

data class CategoryRow(val category: CategoryEntity, val budgetLimitCents: Long?)

@HiltViewModel
class CategoriesViewModel @Inject constructor(
    private val repository: BudgetRepository,
) : ViewModel() {

    private val month = currentMonthRange().key

    val rows: StateFlow<List<CategoryRow>> = combine(
        repository.observeCategories(),
        repository.observeBudgetsForMonth(month),
    ) { categories, budgets ->
        val limitByCategory = budgets.associate { it.categoryId to it.limitCents }
        categories.map { CategoryRow(it, limitByCategory[it.id]) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun addCategory(name: String, isIncome: Boolean) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.addCategory(name.trim(), icon = "category", isIncome = isIncome) }
    }

    fun deleteCategory(id: Long) {
        viewModelScope.launch { repository.deleteCategory(id) }
    }

    /** Returns an error message, or null on success. */
    fun renameCategory(id: Long, name: String): String? {
        if (name.isBlank()) return "Enter a name"
        viewModelScope.launch { repository.renameCategory(id, name) }
        return null
    }

    fun mergeCategory(fromId: Long, intoId: Long) {
        viewModelScope.launch { repository.mergeCategories(fromId, intoId) }
    }

    /** Returns an error message, or null on success. */
    fun setBudget(categoryId: Long, amountText: String): String? {
        val amount = amountText.toBigDecimalOrNull() ?: return "Enter a valid amount"
        if (amount < BigDecimal.ZERO) return "Enter a valid amount"
        val cents = amount.setScale(2, RoundingMode.HALF_UP).movePointRight(2).toLong()
        viewModelScope.launch { repository.setCategoryBudget(categoryId, month, cents) }
        return null
    }

    fun clearBudget(categoryId: Long) {
        viewModelScope.launch { repository.removeCategoryBudget(categoryId, month) }
    }
}

private fun String.toBigDecimalOrNull(): BigDecimal? = try {
    BigDecimal(this)
} catch (e: NumberFormatException) {
    null
}
