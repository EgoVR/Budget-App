package com.rgeovany.budgetapp.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class AccountEntity(
    /** Plaid's account_id for linked accounts, or a locally-generated id for manual accounts. */
    @PrimaryKey val id: String,
    val name: String,
    val institutionName: String? = null,
    val type: String,
    val currentBalance: Double,
    val availableBalance: Double? = null,
    val currencyCode: String = "USD",
    val isManual: Boolean = false,
)
