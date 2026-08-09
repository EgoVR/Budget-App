package com.rgeovany.budgetapp.data.local

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** User-tunable app preferences — not secrets, so plain (unencrypted) SharedPreferences. */
@Singleton
class SettingsStore @Inject constructor(@ApplicationContext context: Context) {

    private val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    /** Category budget "getting close" alert, as a percent of the limit (0-99). The 100%/exceeded alert is always on. */
    var budgetAlertThresholdPercent: Int
        get() = prefs.getInt(KEY_BUDGET_ALERT_THRESHOLD, DEFAULT_BUDGET_ALERT_THRESHOLD)
        set(value) = prefs.edit { putInt(KEY_BUDGET_ALERT_THRESHOLD, value) }

    /** Background sync frequency, in hours. */
    var syncIntervalHours: Int
        get() = prefs.getInt(KEY_SYNC_INTERVAL_HOURS, DEFAULT_SYNC_INTERVAL_HOURS)
        set(value) = prefs.edit { putInt(KEY_SYNC_INTERVAL_HOURS, value) }

    /** A single synced expense at or above this amount triggers an "unusual transaction" alert. */
    var unusualTransactionThresholdCents: Long
        get() = prefs.getLong(KEY_UNUSUAL_TXN_THRESHOLD, DEFAULT_UNUSUAL_TXN_THRESHOLD_CENTS)
        set(value) = prefs.edit { putLong(KEY_UNUSUAL_TXN_THRESHOLD, value) }

    var biometricLockEnabled: Boolean
        get() = prefs.getBoolean(KEY_BIOMETRIC_LOCK_ENABLED, true)
        set(value) = prefs.edit { putBoolean(KEY_BIOMETRIC_LOCK_ENABLED, value) }

    companion object {
        private const val KEY_BUDGET_ALERT_THRESHOLD = "budget_alert_threshold_percent"
        private const val KEY_SYNC_INTERVAL_HOURS = "sync_interval_hours"
        private const val KEY_UNUSUAL_TXN_THRESHOLD = "unusual_txn_threshold_cents"
        private const val KEY_BIOMETRIC_LOCK_ENABLED = "biometric_lock_enabled"

        const val DEFAULT_BUDGET_ALERT_THRESHOLD = 80
        const val DEFAULT_SYNC_INTERVAL_HOURS = 3
        const val DEFAULT_UNUSUAL_TXN_THRESHOLD_CENTS = 50_000L // $500
    }
}
