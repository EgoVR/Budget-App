package com.rgeovany.budgetapp.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeMode { LIGHT, DARK, SYSTEM }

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

    var themeMode: ThemeMode
        get() = runCatching { ThemeMode.valueOf(prefs.getString(KEY_THEME_MODE, null) ?: "") }
            .getOrDefault(ThemeMode.SYSTEM)
        set(value) = prefs.edit { putString(KEY_THEME_MODE, value.name) }

    /** Reactive theme mode — needed because the theme applies at the app root, outside Settings' own screen. */
    fun observeThemeMode(): Flow<ThemeMode> = callbackFlow {
        trySend(themeMode)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KEY_THEME_MODE) trySend(themeMode)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    companion object {
        private const val KEY_BUDGET_ALERT_THRESHOLD = "budget_alert_threshold_percent"
        private const val KEY_SYNC_INTERVAL_HOURS = "sync_interval_hours"
        private const val KEY_UNUSUAL_TXN_THRESHOLD = "unusual_txn_threshold_cents"
        private const val KEY_BIOMETRIC_LOCK_ENABLED = "biometric_lock_enabled"
        private const val KEY_THEME_MODE = "theme_mode"

        const val DEFAULT_BUDGET_ALERT_THRESHOLD = 80
        const val DEFAULT_SYNC_INTERVAL_HOURS = 3
        const val DEFAULT_UNUSUAL_TXN_THRESHOLD_CENTS = 50_000L // $500
    }
}
