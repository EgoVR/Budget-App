package com.rgeovany.budgetapp.data.repository

import com.rgeovany.budgetapp.data.local.dao.AccountDao
import com.rgeovany.budgetapp.data.local.dao.CategoryBudgetDao
import com.rgeovany.budgetapp.data.local.dao.CategoryBudgetProgress
import com.rgeovany.budgetapp.data.local.dao.CategoryDao
import com.rgeovany.budgetapp.data.local.dao.CategorySpendWithName
import com.rgeovany.budgetapp.data.local.dao.SavingsGoalDao
import com.rgeovany.budgetapp.data.local.dao.TransactionDao
import com.rgeovany.budgetapp.data.local.dao.TransactionWithCategory
import com.rgeovany.budgetapp.data.local.dao.MonthlyIncomeExpense
import com.rgeovany.budgetapp.data.local.dao.WeeklySpend
import com.rgeovany.budgetapp.data.local.entity.AccountEntity
import com.rgeovany.budgetapp.data.local.entity.CategoryBudgetEntity
import com.rgeovany.budgetapp.data.local.entity.CategoryEntity
import com.rgeovany.budgetapp.data.local.entity.SavingsGoalEntity
import com.rgeovany.budgetapp.data.local.entity.TransactionEntity
import com.rgeovany.budgetapp.data.local.entity.TransactionSource
import com.rgeovany.budgetapp.util.MonthRange
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class MonthTotals(val incomeCents: Long, val expenseCents: Long) {
    val netCents: Long get() = incomeCents - expenseCents
}

@Singleton
class BudgetRepository @Inject constructor(
    private val accountDao: AccountDao,
    private val transactionDao: TransactionDao,
    private val categoryDao: CategoryDao,
    private val categoryBudgetDao: CategoryBudgetDao,
    private val savingsGoalDao: SavingsGoalDao,
) {
    suspend fun seedDefaultsIfNeeded() {
        if (categoryDao.observeAll().first().isEmpty()) {
            categoryDao.insertAll(defaultCategories)
        }
        if (accountDao.observeAll().first().none { it.id == MANUAL_ACCOUNT_ID }) {
            accountDao.upsertOne(
                AccountEntity(
                    id = MANUAL_ACCOUNT_ID,
                    name = "Manual",
                    type = "manual",
                    currentBalance = 0.0,
                    isManual = true,
                ),
            )
        }
    }

    fun observeCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAll()

    fun observeMonthTotals(range: MonthRange): Flow<MonthTotals> =
        combine(
            transactionDao.observeTotalIncomeCents(range.startInclusive, range.endExclusive),
            transactionDao.observeTotalExpenseCents(range.startInclusive, range.endExclusive),
        ) { income, expense -> MonthTotals(income, expense) }

    fun observeBudgetProgress(range: MonthRange): Flow<List<CategoryBudgetProgress>> =
        categoryBudgetDao.observeProgressForMonth(range.key, range.startInclusive, range.endExclusive)

    fun observeBudgetsForMonth(month: String): Flow<List<CategoryBudgetEntity>> =
        categoryBudgetDao.observeForMonth(month)

    suspend fun getBudgetProgressOnce(range: MonthRange): List<CategoryBudgetProgress> =
        categoryBudgetDao.getProgressForMonthOnce(range.key, range.startInclusive, range.endExclusive)

    fun observeRecentTransactions(limit: Int = 20): Flow<List<TransactionWithCategory>> =
        transactionDao.observeRecentWithCategory(limit)

    fun observeAllTransactions(): Flow<List<TransactionWithCategory>> = transactionDao.observeAllWithCategory()

    fun observeCategorySpendForRange(range: MonthRange): Flow<List<CategorySpendWithName>> =
        transactionDao.observeCategorySpendForRange(range.startInclusive, range.endExclusive)

    fun observeWeeklyExpense(sinceInclusive: Long): Flow<List<WeeklySpend>> =
        transactionDao.observeWeeklyExpense(sinceInclusive)

    fun observeMonthlyIncomeExpense(sinceInclusive: Long): Flow<List<MonthlyIncomeExpense>> =
        transactionDao.observeMonthlyIncomeExpense(sinceInclusive)

    fun observeTotalBalance(): Flow<Double> = accountDao.observeTotalBalance()

    fun observeAccounts(): Flow<List<AccountEntity>> = accountDao.observeAll()

    suspend fun setAccountHidden(accountId: String, hidden: Boolean) = accountDao.setHidden(accountId, hidden)

    /** Cascades to delete that account's transactions (see TransactionEntity's FK onDelete=CASCADE). */
    suspend fun deleteAccount(accountId: String) = accountDao.delete(accountId)

    suspend fun addManualTransaction(
        amountCents: Long,
        categoryId: Long?,
        date: Long,
        description: String,
        accountId: String = MANUAL_ACCOUNT_ID,
    ) {
        transactionDao.upsertOne(
            TransactionEntity(
                id = UUID.randomUUID().toString(),
                accountId = accountId,
                categoryId = categoryId,
                amountCents = amountCents,
                date = date,
                merchantName = null,
                description = description,
                pending = false,
                source = TransactionSource.MANUAL,
            ),
        )
    }

    suspend fun deleteTransaction(id: String) = transactionDao.delete(id)

    suspend fun getTransaction(id: String): TransactionEntity? = transactionDao.getById(id)

    /** Allowed regardless of source — recategorizing a Plaid-synced transaction is a common correction. */
    suspend fun updateTransactionCategory(id: String, categoryId: Long?) =
        transactionDao.updateCategory(id, categoryId)

    /** Only meaningful for MANUAL transactions — Plaid-sourced amount/description/date come from the bank. */
    suspend fun updateManualTransaction(
        id: String,
        amountCents: Long,
        categoryId: Long?,
        date: Long,
        description: String,
    ) {
        transactionDao.upsertOne(
            TransactionEntity(
                id = id,
                accountId = MANUAL_ACCOUNT_ID,
                categoryId = categoryId,
                amountCents = amountCents,
                date = date,
                merchantName = null,
                description = description,
                pending = false,
                source = TransactionSource.MANUAL,
            ),
        )
    }

    suspend fun addCategory(name: String, icon: String, isIncome: Boolean) {
        categoryDao.insert(CategoryEntity(name = name, icon = icon, isIncome = isIncome))
    }

    suspend fun deleteCategory(id: Long) = categoryDao.delete(id)

    suspend fun setCategoryBudget(categoryId: Long, month: String, limitCents: Long) {
        categoryBudgetDao.upsert(CategoryBudgetEntity(categoryId, month, limitCents))
    }

    suspend fun removeCategoryBudget(categoryId: Long, month: String) =
        categoryBudgetDao.delete(categoryId, month)

    fun observeSavingsGoals(): Flow<List<SavingsGoalEntity>> = savingsGoalDao.observeAll()

    suspend fun upsertSavingsGoal(goal: SavingsGoalEntity): Long = savingsGoalDao.upsert(goal)

    suspend fun deleteSavingsGoal(id: Long) = savingsGoalDao.delete(id)

    companion object {
        const val MANUAL_ACCOUNT_ID = "manual-default"
    }
}
