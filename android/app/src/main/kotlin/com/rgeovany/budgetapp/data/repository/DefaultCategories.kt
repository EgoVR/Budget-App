package com.rgeovany.budgetapp.data.repository

import com.rgeovany.budgetapp.data.local.entity.CategoryEntity

/** Seeded once on first launch; the user can add/edit/delete freely afterward. */
val defaultCategories = listOf(
    CategoryEntity(name = "Income", icon = "payments", isIncome = true),
    CategoryEntity(name = "Groceries", icon = "local_grocery_store"),
    CategoryEntity(name = "Dining", icon = "restaurant"),
    CategoryEntity(name = "Transport", icon = "directions_car"),
    CategoryEntity(name = "Housing", icon = "home"),
    CategoryEntity(name = "Utilities", icon = "bolt"),
    CategoryEntity(name = "Entertainment", icon = "movie"),
    CategoryEntity(name = "Health", icon = "local_hospital"),
    CategoryEntity(name = "Shopping", icon = "shopping_bag"),
    CategoryEntity(name = "Other", icon = "category"),
)
