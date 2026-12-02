package com.rgeovany.budgetapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.rgeovany.budgetapp.data.local.entity.CategoryBudgetEntity
import kotlinx.coroutines.flow.Flow

data class CategoryBudgetProgress(
    val categoryId: Long,
    val categoryName: String,
    val icon: String,
    val limitCents: Long,
    val spentCents: Long,
)

@Dao
interface CategoryBudgetDao {

    @Query("SELECT * FROM category_budgets WHERE month = :month")
    fun observeForMonth(month: String): Flow<List<CategoryBudgetEntity>>

    /**
     * Live progress per budgeted category for the given month, joining each
     * budget's limit against actual spend in that same window — the query
     * the dashboard's budget progress bars are driven by. Transactions on
     * hidden accounts don't count toward spentCents, but the budget row still
     * shows (with $0 spent) even if all its transactions are hidden.
     */
    @Query(
        """
        SELECT c.id AS categoryId, c.name AS categoryName, c.icon AS icon,
               b.limitCents AS limitCents,
               COALESCE(SUM(CASE WHEN t.amountCents > 0 AND t.date BETWEEN :startInclusive AND :endExclusive
                                  AND (a.isHidden = 0 OR a.isHidden IS NULL)
                                  THEN t.amountCents ELSE 0 END), 0) AS spentCents
        FROM category_budgets b
        JOIN categories c ON c.id = b.categoryId
        LEFT JOIN transactions t ON t.categoryId = b.categoryId
        LEFT JOIN accounts a ON a.id = t.accountId
        WHERE b.month = :month
        GROUP BY b.categoryId
        ORDER BY c.name
        """,
    )
    fun observeProgressForMonth(month: String, startInclusive: Long, endExclusive: Long): Flow<List<CategoryBudgetProgress>>

    /** One-shot snapshot of the same query, for the background sync worker's threshold check. */
    @Query(
        """
        SELECT c.id AS categoryId, c.name AS categoryName, c.icon AS icon,
               b.limitCents AS limitCents,
               COALESCE(SUM(CASE WHEN t.amountCents > 0 AND t.date BETWEEN :startInclusive AND :endExclusive
                                  AND (a.isHidden = 0 OR a.isHidden IS NULL)
                                  THEN t.amountCents ELSE 0 END), 0) AS spentCents
        FROM category_budgets b
        JOIN categories c ON c.id = b.categoryId
        LEFT JOIN transactions t ON t.categoryId = b.categoryId
        LEFT JOIN accounts a ON a.id = t.accountId
        WHERE b.month = :month
        GROUP BY b.categoryId
        ORDER BY c.name
        """,
    )
    suspend fun getProgressForMonthOnce(month: String, startInclusive: Long, endExclusive: Long): List<CategoryBudgetProgress>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(budget: CategoryBudgetEntity)

    @Query("DELETE FROM category_budgets WHERE categoryId = :categoryId AND month = :month")
    suspend fun delete(categoryId: Long, month: String)

    /** Used when merging categories — see BudgetRepository.mergeCategories. */
    @Query("SELECT * FROM category_budgets WHERE categoryId = :categoryId")
    suspend fun getAllForCategory(categoryId: Long): List<CategoryBudgetEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM category_budgets WHERE categoryId = :categoryId AND month = :month)")
    suspend fun exists(categoryId: Long, month: String): Boolean

    @Query("DELETE FROM category_budgets WHERE categoryId = :categoryId")
    suspend fun deleteAllForCategory(categoryId: Long)
}
