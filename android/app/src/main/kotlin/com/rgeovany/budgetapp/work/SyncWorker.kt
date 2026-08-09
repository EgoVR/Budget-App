package com.rgeovany.budgetapp.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.rgeovany.budgetapp.data.repository.BudgetRepository
import com.rgeovany.budgetapp.data.repository.PlaidSyncRepository
import com.rgeovany.budgetapp.notifications.BudgetNotifier
import com.rgeovany.budgetapp.notifications.NotifiedThresholdsStore
import com.rgeovany.budgetapp.util.currentMonthRange
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/** Periodic background sync — no-ops until a bank account is linked. Also checks budget thresholds after each sync. */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val plaidSyncRepository: PlaidSyncRepository,
    private val budgetRepository: BudgetRepository,
    private val notifier: BudgetNotifier,
    private val notifiedThresholds: NotifiedThresholdsStore,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!plaidSyncRepository.isLinked) return Result.success()
        return try {
            plaidSyncRepository.syncAccounts()
            plaidSyncRepository.syncTransactions()
            checkBudgetThresholds()
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private suspend fun checkBudgetThresholds() {
        val range = currentMonthRange()
        for (progress in budgetRepository.getBudgetProgressOnce(range)) {
            if (progress.limitCents <= 0) continue
            val fraction = progress.spentCents.toFloat() / progress.limitCents

            val threshold = when {
                fraction >= 1f -> 100
                fraction >= 0.8f -> 80
                else -> continue
            }

            if (!notifiedThresholds.hasNotified(progress.categoryId, range.key, threshold)) {
                notifier.notifyBudgetThreshold(progress.categoryId, progress.categoryName, fraction)
                notifiedThresholds.markNotified(progress.categoryId, range.key, threshold)
            }
        }
    }
}
