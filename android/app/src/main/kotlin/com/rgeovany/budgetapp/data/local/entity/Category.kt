package com.rgeovany.budgetapp.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Icon identifier resolved to a Material icon in the UI layer. */
    val icon: String,
    /** Plaid's personal_finance_category.primary, when seeded from a synced transaction. */
    val plaidPrimaryCategory: String? = null,
    val isIncome: Boolean = false,
)
