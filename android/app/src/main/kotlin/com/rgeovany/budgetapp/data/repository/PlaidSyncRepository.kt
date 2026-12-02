package com.rgeovany.budgetapp.data.repository

import com.rgeovany.budgetapp.data.local.SecureStore
import com.rgeovany.budgetapp.data.local.dao.AccountDao
import com.rgeovany.budgetapp.data.local.dao.CategoryDao
import com.rgeovany.budgetapp.data.local.dao.MerchantOverrideDao
import com.rgeovany.budgetapp.data.local.dao.TransactionDao
import com.rgeovany.budgetapp.data.local.entity.AccountEntity
import com.rgeovany.budgetapp.data.local.entity.CategoryEntity
import com.rgeovany.budgetapp.data.local.entity.TransactionEntity
import com.rgeovany.budgetapp.data.local.entity.TransactionSource
import com.rgeovany.budgetapp.data.remote.AccountsRequest
import com.rgeovany.budgetapp.data.remote.BackendApi
import com.rgeovany.budgetapp.data.remote.ExchangeTokenRequest
import com.rgeovany.budgetapp.data.remote.PlaidAccountDto
import com.rgeovany.budgetapp.data.remote.PlaidTransactionDto
import com.rgeovany.budgetapp.data.remote.SyncTransactionsRequest
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToLong

/** [newlyAdded] excludes modified/removed — the set worth checking for "unusual transaction" alerts. */
data class SyncResult(val touched: Int, val newlyAdded: List<TransactionEntity>)

/**
 * Bridges the backend's Plaid proxy into the local Room database. This is the
 * only place Plaid data crosses into the app's own domain model — the backend
 * itself never sees or stores it (see backend/README.md).
 */
@Singleton
class PlaidSyncRepository @Inject constructor(
    private val backendApi: BackendApi,
    private val secureStore: SecureStore,
    private val accountDao: AccountDao,
    private val transactionDao: TransactionDao,
    private val categoryDao: CategoryDao,
    private val merchantOverrideDao: MerchantOverrideDao,
) {
    val isLinked: Boolean get() = secureStore.plaidAccessToken != null

    /** Forgets the linked bank's access token/cursor. Already-synced accounts and transactions are left in place. */
    fun unlink() = secureStore.clear()

    suspend fun createLinkToken(): String = backendApi.createLinkToken().link_token

    /** Exchanges Link's public_token for an access_token and does the first full sync. */
    suspend fun linkAndSync(publicToken: String): Result<SyncResult> = runCatching {
        val exchange = backendApi.exchangePublicToken(ExchangeTokenRequest(publicToken))
        secureStore.plaidAccessToken = exchange.access_token
        secureStore.transactionsSyncCursor = null
        syncAccounts()
        syncTransactions()
    }

    suspend fun syncAccounts() {
        val accessToken = secureStore.plaidAccessToken ?: return
        val response = backendApi.getAccounts(AccountsRequest(accessToken))
        // Preserve isHidden across re-syncs — a plain REPLACE upsert would reset it to false every time.
        val entities = response.accounts.map { dto ->
            val wasHidden = accountDao.isHidden(dto.account_id) ?: false
            dto.toAccountEntity(isHidden = wasHidden)
        }
        accountDao.upsert(entities)
    }

    /** Loops sync-transactions until has_more is false, per Plaid's own recommended pattern. */
    suspend fun syncTransactions(): SyncResult {
        val accessToken = secureStore.plaidAccessToken ?: return SyncResult(0, emptyList())
        var touched = 0
        val newlyAdded = mutableListOf<TransactionEntity>()
        var hasMore = true

        while (hasMore) {
            val response = backendApi.syncTransactions(
                SyncTransactionsRequest(accessToken, secureStore.transactionsSyncCursor),
            )

            if (response.added.isNotEmpty()) {
                val entities = response.added.map { it.toTransactionEntity() }
                transactionDao.upsert(entities)
                newlyAdded += entities
                touched += entities.size
            }
            if (response.modified.isNotEmpty()) {
                val entities = response.modified.map { it.toTransactionEntity() }
                transactionDao.upsert(entities)
                touched += entities.size
            }
            if (response.removed.isNotEmpty()) {
                transactionDao.deleteByIds(response.removed.map { it.transaction_id })
                touched += response.removed.size
            }

            secureStore.transactionsSyncCursor = response.next_cursor
            hasMore = response.has_more
        }
        return SyncResult(touched, newlyAdded)
    }

    private suspend fun PlaidTransactionDto.toTransactionEntity(): TransactionEntity {
        val categoryId = merchantOverrideDao.findCategoryId(merchant_name ?: name)
            ?: personal_finance_category?.primary?.let { resolveCategoryId(it) }
        return TransactionEntity(
            id = transaction_id,
            accountId = account_id,
            categoryId = categoryId,
            amountCents = (amount * 100).roundToLong(),
            date = LocalDate.parse(date).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            merchantName = merchant_name,
            description = name,
            pending = pending,
            source = TransactionSource.PLAID,
        )
    }

    /**
     * Finds (or lazily creates) the local category matching a Plaid
     * personal_finance_category.primary value. Only called from the single
     * sequential syncTransactions loop, so no concurrent-insert race to guard against.
     */
    private suspend fun resolveCategoryId(plaidPrimaryCategory: String): Long {
        categoryDao.findByPlaidPrimary(plaidPrimaryCategory)?.let { return it.id }
        val readableName = plaidPrimaryCategory.lowercase()
            .split('_')
            .joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
        return categoryDao.insert(
            CategoryEntity(name = readableName, icon = "category", plaidPrimaryCategory = plaidPrimaryCategory),
        )
    }

    private fun PlaidAccountDto.toAccountEntity(isHidden: Boolean) = AccountEntity(
        id = account_id,
        name = name,
        type = subtype ?: type,
        currentBalance = balances.current ?: 0.0,
        availableBalance = balances.available,
        currencyCode = balances.iso_currency_code ?: "USD",
        isManual = false,
        mask = mask,
        isHidden = isHidden,
    )
}
