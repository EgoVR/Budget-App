package com.rgeovany.budgetapp.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.rgeovany.budgetapp.data.local.entity.MerchantOverrideEntity

/**
 * [MerchantOverrideEntity.merchantKey] is a user-chosen substring (e.g. "steam", "amazon"),
 * not an exact normalized name — matching is "does the transaction's name contain this text",
 * so one rule catches every raw descriptor variant that includes the keyword. The most specific
 * (longest) matching keyword wins when more than one rule could apply to the same transaction.
 */
@Dao
interface MerchantOverrideDao {
    @Query("SELECT * FROM merchant_overrides WHERE merchantKey = :matchText")
    suspend fun findByMatchText(matchText: String): MerchantOverrideEntity?

    @Query(
        """
        SELECT * FROM merchant_overrides
        WHERE LOWER(:name) LIKE '%' || merchantKey || '%'
        ORDER BY LENGTH(merchantKey) DESC
        LIMIT 1
        """,
    )
    suspend fun findMatchingRule(name: String): MerchantOverrideEntity?

    @Query(
        """
        SELECT categoryId FROM merchant_overrides
        WHERE LOWER(:name) LIKE '%' || merchantKey || '%' AND categoryId IS NOT NULL
        ORDER BY LENGTH(merchantKey) DESC
        LIMIT 1
        """,
    )
    suspend fun findCategoryId(name: String): Long?

    @Query("SELECT COUNT(*) FROM transactions WHERE LOWER(COALESCE(merchantName, description)) LIKE '%' || :matchText || '%'")
    suspend fun countMatchingTransactions(matchText: String): Int

    /** Sets only categoryId, leaving any existing nickname for this rule untouched. */
    @Query(
        """
        INSERT INTO merchant_overrides (merchantKey, categoryId, nickname)
        VALUES (:matchText, :categoryId, NULL)
        ON CONFLICT(merchantKey) DO UPDATE SET categoryId = :categoryId
        """,
    )
    suspend fun setCategoryOverride(matchText: String, categoryId: Long?)

    /** Sets only nickname, leaving any existing categoryId for this rule untouched. */
    @Query(
        """
        INSERT INTO merchant_overrides (merchantKey, categoryId, nickname)
        VALUES (:matchText, NULL, :nickname)
        ON CONFLICT(merchantKey) DO UPDATE SET nickname = :nickname
        """,
    )
    suspend fun setNicknameOverride(matchText: String, nickname: String?)

    @Query("UPDATE merchant_overrides SET categoryId = :toId WHERE categoryId = :fromId")
    suspend fun reassignCategory(fromId: Long, toId: Long)
}
