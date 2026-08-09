package com.rgeovany.budgetapp.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Holds the Plaid access token(s) on-device, encrypted with a key that never
 * leaves the Android Keystore. This is the only place bank-linking secrets
 * are persisted — the backend never stores them.
 */
@Singleton
class SecureStore @Inject constructor(@ApplicationContext context: Context) {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        "budget_secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    var plaidAccessToken: String?
        get() = prefs.getString(KEY_PLAID_ACCESS_TOKEN, null)
        set(value) = prefs.edit().putString(KEY_PLAID_ACCESS_TOKEN, value).apply()

    var transactionsSyncCursor: String?
        get() = prefs.getString(KEY_SYNC_CURSOR, null)
        set(value) = prefs.edit().putString(KEY_SYNC_CURSOR, value).apply()

    fun clear() = prefs.edit().clear().apply()

    private companion object {
        const val KEY_PLAID_ACCESS_TOKEN = "plaid_access_token"
        const val KEY_SYNC_CURSOR = "transactions_sync_cursor"
    }
}
