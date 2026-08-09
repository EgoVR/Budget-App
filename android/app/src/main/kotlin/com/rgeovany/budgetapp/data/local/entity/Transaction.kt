package com.rgeovany.budgetapp.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TransactionSource { PLAID, MANUAL }

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("accountId"), Index("categoryId"), Index("date")],
)
data class TransactionEntity(
    /** Plaid's transaction_id when synced, or a generated UUID for manual entries. */
    @PrimaryKey val id: String,
    val accountId: String,
    val categoryId: Long?,
    /** Minor currency units (cents). Positive = money out (expense), negative = money in (income) — matches Plaid's sign convention. */
    val amountCents: Long,
    /** Epoch millis, day precision. */
    val date: Long,
    val merchantName: String?,
    val description: String,
    val pending: Boolean,
    val source: TransactionSource,
)
