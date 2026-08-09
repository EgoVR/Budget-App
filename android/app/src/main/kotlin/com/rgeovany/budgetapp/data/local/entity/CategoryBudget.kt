package com.rgeovany.budgetapp.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/** One spending limit per category per calendar month, e.g. Groceries / 2026-08 / $400. */
@Entity(
    tableName = "category_budgets",
    primaryKeys = ["categoryId", "month"],
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("categoryId")],
)
data class CategoryBudgetEntity(
    val categoryId: Long,
    /** "yyyy-MM" */
    val month: String,
    val limitCents: Long,
)
