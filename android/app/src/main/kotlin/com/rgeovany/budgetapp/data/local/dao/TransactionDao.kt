package com.rgeovany.budgetapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.rgeovany.budgetapp.data.local.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

data class CategorySpendWithName(val categoryName: String, val totalCents: Long)

data class WeeklySpend(val weekKey: String, val totalCents: Long)

data class MonthlyIncomeExpense(val monthKey: String, val incomeCents: Long, val expenseCents: Long)

data class TransactionWithCategory(
    val id: String,
    val amountCents: Long,
    val date: Long,
    val merchantName: String?,
    val description: String,
    val pending: Boolean,
    val categoryName: String?,
    val categoryIcon: String?,
)

/** Every read query excludes transactions on hidden accounts (see AccountEntity.isHidden). */
@Dao
interface TransactionDao {

    @Query(
        """
        SELECT t.id AS id, t.amountCents AS amountCents, t.date AS date,
               t.merchantName AS merchantName, t.description AS description, t.pending AS pending,
               c.name AS categoryName, c.icon AS categoryIcon
        FROM transactions t
        LEFT JOIN categories c ON c.id = t.categoryId
        JOIN accounts a ON a.id = t.accountId AND a.isHidden = 0
        ORDER BY t.date DESC, t.id DESC
        LIMIT :limit
        """,
    )
    fun observeRecentWithCategory(limit: Int): Flow<List<TransactionWithCategory>>

    @Query(
        """
        SELECT t.id AS id, t.amountCents AS amountCents, t.date AS date,
               t.merchantName AS merchantName, t.description AS description, t.pending AS pending,
               c.name AS categoryName, c.icon AS categoryIcon
        FROM transactions t
        LEFT JOIN categories c ON c.id = t.categoryId
        JOIN accounts a ON a.id = t.accountId AND a.isHidden = 0
        ORDER BY t.date DESC, t.id DESC
        """,
    )
    fun observeAllWithCategory(): Flow<List<TransactionWithCategory>>

    /** amountCents > 0 is an expense (money out) — see TransactionEntity's sign convention. */
    @Query(
        """
        SELECT COALESCE(SUM(t.amountCents), 0) FROM transactions t
        JOIN accounts a ON a.id = t.accountId AND a.isHidden = 0
        WHERE t.amountCents > 0 AND t.date BETWEEN :startInclusive AND :endExclusive
        """,
    )
    fun observeTotalExpenseCents(startInclusive: Long, endExclusive: Long): Flow<Long>

    @Query(
        """
        SELECT COALESCE(-SUM(t.amountCents), 0) FROM transactions t
        JOIN accounts a ON a.id = t.accountId AND a.isHidden = 0
        WHERE t.amountCents < 0 AND t.date BETWEEN :startInclusive AND :endExclusive
        """,
    )
    fun observeTotalIncomeCents(startInclusive: Long, endExclusive: Long): Flow<Long>

    @Query(
        """
        SELECT COALESCE(c.name, 'Uncategorized') AS categoryName, SUM(t.amountCents) AS totalCents
        FROM transactions t
        LEFT JOIN categories c ON c.id = t.categoryId
        JOIN accounts a ON a.id = t.accountId AND a.isHidden = 0
        WHERE t.amountCents > 0 AND t.date BETWEEN :startInclusive AND :endExclusive
        GROUP BY t.categoryId
        ORDER BY totalCents DESC
        """,
    )
    fun observeCategorySpendForRange(startInclusive: Long, endExclusive: Long): Flow<List<CategorySpendWithName>>

    /** Buckets expenses into ISO-ish year-week keys ("YYYY-WW") for a trend chart. */
    @Query(
        """
        SELECT strftime('%Y-%W', t.date / 1000, 'unixepoch') AS weekKey, SUM(t.amountCents) AS totalCents
        FROM transactions t
        JOIN accounts a ON a.id = t.accountId AND a.isHidden = 0
        WHERE t.amountCents > 0 AND t.date >= :sinceInclusive
        GROUP BY weekKey
        ORDER BY weekKey
        """,
    )
    fun observeWeeklyExpense(sinceInclusive: Long): Flow<List<WeeklySpend>>

    /** Buckets income vs expense into "YYYY-MM" keys for a multi-month comparison chart. */
    @Query(
        """
        SELECT strftime('%Y-%m', t.date / 1000, 'unixepoch') AS monthKey,
               COALESCE(-SUM(CASE WHEN t.amountCents < 0 THEN t.amountCents ELSE 0 END), 0) AS incomeCents,
               COALESCE(SUM(CASE WHEN t.amountCents > 0 THEN t.amountCents ELSE 0 END), 0) AS expenseCents
        FROM transactions t
        JOIN accounts a ON a.id = t.accountId AND a.isHidden = 0
        WHERE t.date >= :sinceInclusive
        GROUP BY monthKey
        ORDER BY monthKey
        """,
    )
    fun observeMonthlyIncomeExpense(sinceInclusive: Long): Flow<List<MonthlyIncomeExpense>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: String): TransactionEntity?

    @Query("UPDATE transactions SET categoryId = :categoryId WHERE id = :id")
    suspend fun updateCategory(id: String, categoryId: Long?)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(transactions: List<TransactionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOne(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun delete(id: String)
}
