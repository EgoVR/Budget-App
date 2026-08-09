package com.rgeovany.budgetapp.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetCents: Long,
    /** Epoch millis. */
    val targetDate: Long,
    /** Manually-tracked progress, since local-only balances aren't auto-derived from a specific "savings" account. */
    val savedSoFarCents: Long = 0,
)
