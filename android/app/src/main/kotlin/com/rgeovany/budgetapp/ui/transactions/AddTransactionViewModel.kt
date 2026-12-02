package com.rgeovany.budgetapp.ui.transactions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rgeovany.budgetapp.data.local.entity.CategoryEntity
import com.rgeovany.budgetapp.data.local.entity.TransactionSource
import com.rgeovany.budgetapp.data.repository.BudgetRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject

data class LoadedTransaction(
    val id: String,
    val amountCents: Long,
    /** The bank's own raw name — always shown somewhere on this screen even when a nickname is set. */
    val description: String,
    val categoryId: Long?,
    val isManual: Boolean,
    val date: Long,
    val nickname: String?,
    /** Substring rule driving category/nickname matching for this merchant — see BudgetRepository.applyMerchantRule. Blank for manual entries. */
    val matchText: String,
)

@HiltViewModel
class AddTransactionViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: BudgetRepository,
) : ViewModel() {

    private val transactionId: String? = savedStateHandle["transactionId"]
    val isEditMode: Boolean = transactionId != null

    val categories: StateFlow<List<CategoryEntity>> = repository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _loadedTransaction = MutableStateFlow<LoadedTransaction?>(null)
    val loadedTransaction: StateFlow<LoadedTransaction?> = _loadedTransaction.asStateFlow()

    private val _matchingCount = MutableStateFlow<Int?>(null)
    /** How many existing transactions the current match-text would catch — null until first computed. */
    val matchingCount: StateFlow<Int?> = _matchingCount.asStateFlow()

    private var matchingCountJob: Job? = null

    init {
        transactionId?.let { id ->
            viewModelScope.launch {
                val txn = repository.getTransaction(id) ?: return@launch
                val rule = repository.getMerchantRuleForTransaction(id)
                _loadedTransaction.value = LoadedTransaction(
                    id = txn.id,
                    amountCents = txn.amountCents,
                    description = txn.merchantName ?: txn.description,
                    categoryId = txn.categoryId,
                    isManual = txn.source == TransactionSource.MANUAL,
                    date = txn.date,
                    nickname = rule?.nickname,
                    matchText = rule?.merchantKey ?: "",
                )
                rule?.merchantKey?.let { onMatchTextChanged(it) }
            }
        }
    }

    /** Recomputes the live "N transactions match" preview as the user edits the match-text field. */
    fun onMatchTextChanged(matchText: String) {
        matchingCountJob?.cancel()
        matchingCountJob = viewModelScope.launch {
            _matchingCount.value = repository.countMatchingTransactions(matchText)
        }
    }

    /** Returns an error message, or null on success. */
    fun submit(
        amountText: String,
        description: String,
        categoryId: Long?,
        isExpense: Boolean,
        matchText: String,
        nickname: String,
        onDone: () -> Unit,
    ): String? {
        val loaded = _loadedTransaction.value

        // Editing a Plaid-sourced transaction: only category/match-text/nickname are editable, amount/description come from the bank.
        if (transactionId != null && loaded?.isManual == false) {
            viewModelScope.launch {
                repository.applyMerchantRule(matchText, categoryId, nickname)
                onDone()
            }
            return null
        }

        val amount = amountText.toBigDecimalOrNull()
        if (amount == null || amount <= BigDecimal.ZERO) return "Enter a valid amount"
        if (description.isBlank()) return "Enter a description"

        val cents = amount.setScale(2, RoundingMode.HALF_UP).movePointRight(2).toLong()
        val signedCents = if (isExpense) cents else -cents

        viewModelScope.launch {
            if (transactionId != null) {
                repository.updateManualTransaction(
                    id = transactionId,
                    amountCents = signedCents,
                    categoryId = categoryId,
                    date = loaded?.date ?: System.currentTimeMillis(),
                    description = description.trim(),
                )
            } else {
                repository.addManualTransaction(
                    amountCents = signedCents,
                    categoryId = categoryId,
                    date = System.currentTimeMillis(),
                    description = description.trim(),
                )
            }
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
