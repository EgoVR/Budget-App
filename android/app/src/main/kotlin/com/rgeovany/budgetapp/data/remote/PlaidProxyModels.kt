package com.rgeovany.budgetapp.data.remote

import kotlinx.serialization.Serializable

@Serializable
data class LinkTokenResponse(val link_token: String)

@Serializable
data class ExchangeTokenRequest(val public_token: String)

@Serializable
data class ExchangeTokenResponse(val access_token: String, val item_id: String)

@Serializable
data class SyncTransactionsRequest(val access_token: String, val cursor: String? = null)

@Serializable
data class SyncTransactionsResponse(
    val added: List<PlaidTransactionDto>,
    val modified: List<PlaidTransactionDto>,
    val removed: List<PlaidRemovedTransactionDto>,
    val next_cursor: String,
    val has_more: Boolean,
)

@Serializable
data class PlaidTransactionDto(
    val transaction_id: String,
    val account_id: String,
    val amount: Double,
    val iso_currency_code: String? = null,
    val date: String,
    val merchant_name: String? = null,
    val name: String,
    val pending: Boolean,
    val personal_finance_category: PlaidCategoryDto? = null,
)

@Serializable
data class PlaidCategoryDto(
    val primary: String,
    val detailed: String,
)

@Serializable
data class PlaidRemovedTransactionDto(val transaction_id: String)

@Serializable
data class AccountsRequest(val access_token: String)

@Serializable
data class AccountsResponse(val accounts: List<PlaidAccountDto>)

@Serializable
data class PlaidAccountDto(
    val account_id: String,
    val name: String,
    val type: String,
    val subtype: String? = null,
    val mask: String? = null,
    val balances: PlaidBalancesDto,
)

@Serializable
data class PlaidBalancesDto(
    val available: Double? = null,
    val current: Double? = null,
    val iso_currency_code: String? = null,
)
