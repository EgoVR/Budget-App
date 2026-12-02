package com.rgeovany.budgetapp.notifications

import com.rgeovany.budgetapp.data.local.SettingsStore
import com.rgeovany.budgetapp.data.local.entity.TransactionEntity
import com.rgeovany.budgetapp.data.repository.BudgetRepository
import com.rgeovany.budgetapp.util.currentMonthRange
import com.rgeovany.budgetapp.util.pacingMessage
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Runs after any sync (background or manual "sync now") to raise budget-threshold
 * and unusual-transaction alerts. Shared so both trigger points behave identically.
 */
@Singleton
class SyncAlertsChecker @Inject constructor(
    private val budgetRepository: BudgetRepository,
    private val settingsStore: SettingsStore,
    private val notifier: BudgetNotifier,
    private val notifiedThresholds: NotifiedThresholdsStore,
) {
    /** [newlyAdded] should exclude modified/removed transactions — only genuinely new ones are "unusual" candidates. */
    suspend fun checkAfterSync(newlyAdded: List<TransactionEntity>) {
        checkBudgetThresholds()
        checkUnusualTransactions(newlyAdded)
    }

    private suspend fun checkBudgetThresholds() {
        val range = currentMonthRange()
        val warnAt = settingsStore.budgetAlertThresholdPercent
        for (progress in budgetRepository.getBudgetProgressOnce(range)) {
            if (progress.limitCents <= 0) continue
            val fraction = progress.spentCents.toFloat() / progress.limitCents

            val threshold = when {
                fraction >= 1f -> 100
                fraction * 100 >= warnAt -> warnAt
                else -> continue
            }

            if (!notifiedThresholds.hasNotified(progress.categoryId, range.key, threshold)) {
                notifier.notifyBudgetThreshold(
                    progress.categoryId,
                    progress.categoryName,
                    fraction,
                    warnAt,
                    pacingMessage = progress.pacingMessage(),
                )
                notifiedThresholds.markNotified(progress.categoryId, range.key, threshold)
            }
        }
    }

    private fun checkUnusualTransactions(newlyAdded: List<TransactionEntity>) {
        val thresholdCents = settingsStore.unusualTransactionThresholdCents
        for (transaction in newlyAdded) {
            // amountCents > 0 is an expense; large incoming transfers/income aren't "unusual spending".
            if (transaction.amountCents >= thresholdCents) {
                notifier.notifyUnusualTransaction(transaction)
            }
        }
    }
}
