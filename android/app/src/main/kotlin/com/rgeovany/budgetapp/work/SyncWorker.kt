package com.rgeovany.budgetapp.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.rgeovany.budgetapp.data.repository.PlaidSyncRepository
import com.rgeovany.budgetapp.notifications.SyncAlertsChecker
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/** Periodic background sync — no-ops until a bank account is linked. Also checks budget/transaction alerts after each sync. */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val plaidSyncRepository: PlaidSyncRepository,
    private val alertsChecker: SyncAlertsChecker,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!plaidSyncRepository.isLinked) return Result.success()
        return try {
            plaidSyncRepository.syncAccounts()
            val result = plaidSyncRepository.syncTransactions()
            alertsChecker.checkAfterSync(result.newlyAdded)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
