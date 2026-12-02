package com.rgeovany.budgetapp.di

import android.content.Context
import androidx.room.Room
import com.rgeovany.budgetapp.data.local.AppDatabase
import com.rgeovany.budgetapp.data.local.MIGRATION_1_2
import com.rgeovany.budgetapp.data.local.MIGRATION_2_3
import com.rgeovany.budgetapp.data.local.dao.AccountDao
import com.rgeovany.budgetapp.data.local.dao.CategoryBudgetDao
import com.rgeovany.budgetapp.data.local.dao.CategoryDao
import com.rgeovany.budgetapp.data.local.dao.MerchantOverrideDao
import com.rgeovany.budgetapp.data.local.dao.SavingsGoalDao
import com.rgeovany.budgetapp.data.local.dao.TransactionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "budget_app.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            .build()

    @Provides
    fun provideAccountDao(db: AppDatabase): AccountDao = db.accountDao()

    @Provides
    fun provideTransactionDao(db: AppDatabase): TransactionDao = db.transactionDao()

    @Provides
    fun provideCategoryDao(db: AppDatabase): CategoryDao = db.categoryDao()

    @Provides
    fun provideCategoryBudgetDao(db: AppDatabase): CategoryBudgetDao = db.categoryBudgetDao()

    @Provides
    fun provideSavingsGoalDao(db: AppDatabase): SavingsGoalDao = db.savingsGoalDao()

    @Provides
    fun provideMerchantOverrideDao(db: AppDatabase): MerchantOverrideDao = db.merchantOverrideDao()
}
