package com.rgeovany.budgetapp.ui.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rgeovany.budgetapp.data.local.entity.SavingsGoalEntity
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
class GoalsViewModel @Inject constructor(
    private val repository: BudgetRepository,
) : ViewModel() {

    val goals: StateFlow<List<SavingsGoalEntity>> = repository.observeSavingsGoals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Returns an error message, or null on success. */
    fun addGoal(name: String, targetText: String, targetDateMillis: Long?): String? {
        if (name.isBlank()) return "Enter a name"
        val target = targetText.toBigDecimalOrNull()
        if (target == null || target <= BigDecimal.ZERO) return "Enter a valid target amount"
        if (targetDateMillis == null) return "Pick a target date"

        val cents = target.setScale(2, RoundingMode.HALF_UP).movePointRight(2).toLong()
        viewModelScope.launch {
            repository.upsertSavingsGoal(
                SavingsGoalEntity(name = name.trim(), targetCents = cents, targetDate = targetDateMillis),
            )
        }
        return null
    }

    /** Returns an error message, or null on success. */
    fun updateSavedSoFar(goal: SavingsGoalEntity, savedSoFarText: String): String? {
        val saved = savedSoFarText.toBigDecimalOrNull()
        if (saved == null || saved < BigDecimal.ZERO) return "Enter a valid amount"
        val cents = saved.setScale(2, RoundingMode.HALF_UP).movePointRight(2).toLong()
        viewModelScope.launch { repository.upsertSavingsGoal(goal.copy(savedSoFarCents = cents)) }
        return null
    }

    fun deleteGoal(id: Long) {
        viewModelScope.launch { repository.deleteSavingsGoal(id) }
    }
}

private fun String.toBigDecimalOrNull(): BigDecimal? = try {
    BigDecimal(this)
} catch (e: NumberFormatException) {
    null
}
