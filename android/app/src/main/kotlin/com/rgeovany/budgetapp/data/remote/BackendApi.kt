package com.rgeovany.budgetapp.data.remote

import retrofit2.http.Body
import retrofit2.http.POST

/** Talks only to our own Vercel proxy — never directly to Plaid. */
interface BackendApi {

    @POST("api/plaid/create-link-token")
    suspend fun createLinkToken(): LinkTokenResponse

    @POST("api/plaid/exchange-public-token")
    suspend fun exchangePublicToken(@Body body: ExchangeTokenRequest): ExchangeTokenResponse

    @POST("api/plaid/sync-transactions")
    suspend fun syncTransactions(@Body body: SyncTransactionsRequest): SyncTransactionsResponse

    @POST("api/plaid/accounts")
    suspend fun getAccounts(@Body body: AccountsRequest): AccountsResponse
}
