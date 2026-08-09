package com.rgeovany.budgetapp.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.rgeovany.budgetapp.data.local.dao.AccountDao
import com.rgeovany.budgetapp.data.local.dao.CategoryBudgetDao
import com.rgeovany.budgetapp.data.local.dao.CategoryDao
import com.rgeovany.budgetapp.data.local.dao.SavingsGoalDao
import com.rgeovany.budgetapp.data.local.dao.TransactionDao
import com.rgeovany.budgetapp.data.local.entity.AccountEntity
import com.rgeovany.budgetapp.data.local.entity.CategoryBudgetEntity
import com.rgeovany.budgetapp.data.local.entity.CategoryEntity
import com.rgeovany.budgetapp.data.local.entity.SavingsGoalEntity
import com.rgeovany.budgetapp.data.local.entity.TransactionEntity

@Database(
    entities = [
        AccountEntity::class,
        TransactionEntity::class,
        CategoryEntity::class,
        CategoryBudgetEntity::class,
        SavingsGoalEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun categoryBudgetDao(): CategoryBudgetDao
    abstract fun savingsGoalDao(): SavingsGoalDao
}
