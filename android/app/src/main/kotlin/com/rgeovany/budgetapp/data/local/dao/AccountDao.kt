package com.rgeovany.budgetapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.rgeovany.budgetapp.data.local.entity.AccountEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY name")
    fun observeAll(): Flow<List<AccountEntity>>

    @Query("SELECT COALESCE(SUM(currentBalance), 0) FROM accounts WHERE isHidden = 0")
    fun observeTotalBalance(): Flow<Double>

    @Query("SELECT isHidden FROM accounts WHERE id = :accountId")
    suspend fun isHidden(accountId: String): Boolean?

    @Query("UPDATE accounts SET isHidden = :hidden WHERE id = :accountId")
    suspend fun setHidden(accountId: String, hidden: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(accounts: List<AccountEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOne(account: AccountEntity)

    @Query("DELETE FROM accounts WHERE id = :accountId")
    suspend fun delete(accountId: String)
}
