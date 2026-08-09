package com.rgeovany.budgetapp.notifications

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Tracks which (category, month, threshold) alerts have already fired, so the sync worker doesn't repeat them every run. */
@Singleton
class NotifiedThresholdsStore @Inject constructor(@ApplicationContext context: Context) {

    private val prefs = context.getSharedPreferences("notified_thresholds", Context.MODE_PRIVATE)

    fun hasNotified(categoryId: Long, month: String, thresholdPercent: Int): Boolean =
        prefs.getBoolean(key(categoryId, month, thresholdPercent), false)

    fun markNotified(categoryId: Long, month: String, thresholdPercent: Int) {
        prefs.edit { putBoolean(key(categoryId, month, thresholdPercent), true) }
    }

    private fun key(categoryId: Long, month: String, thresholdPercent: Int) = "$categoryId-$month-$thresholdPercent"
}
