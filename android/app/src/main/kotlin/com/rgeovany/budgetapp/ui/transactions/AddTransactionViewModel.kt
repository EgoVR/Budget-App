package com.rgeovany.budgetapp.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rgeovany.budgetapp.data.local.entity.CategoryEntity
import com.rgeovany.budgetapp.data.repository.BudgetRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject

@HiltViewModel
class AddTransactionViewModel @Inject constructor(
    private val repository: BudgetRepository,
) : ViewModel() {

    val categories: StateFlow<List<CategoryEntity>> = repository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Returns an error message, or null on success. */
    fun submit(amountText: String, description: String, categoryId: Long?, isExpense: Boolean, onDone: () -> Unit): String? {
        val amount = amountText.toBigDecimalOrNull()
        if (amount == null || amount <= BigDecimal.ZERO) {
            return "Enter a valid amount"
        }
        if (description.isBlank()) {
            return "Enter a description"
        }

        val cents = amount.setScale(2, RoundingMode.HALF_UP).movePointRight(2).toLong()
        val signedCents = if (isExpense) cents else -cents

        viewModelScope.launch {
            repository.addManualTransaction(
                amountCents = signedCents,
                categoryId = categoryId,
                date = System.currentTimeMillis(),
                description = description.trim(),
            )
            onDone()
        }
        return null
    }
}

private fun String.toBigDecimalOrNull(): BigDecimal? = try {
    BigDecimal(this)
} catch (e: NumberFormatException) {
    null
}
