package com.rgeovany.budgetapp.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.rgeovany.budgetapp.R
import com.rgeovany.budgetapp.data.local.entity.TransactionEntity
import com.rgeovany.budgetapp.util.centsToCurrencyString
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

private const val BUDGET_CHANNEL_ID = "budget_alerts"
private const val TRANSACTION_CHANNEL_ID = "transaction_alerts"

@Singleton
class BudgetNotifier @Inject constructor(@ApplicationContext private val context: Context) {

    init {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(BUDGET_CHANNEL_ID, "Budget alerts", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = "Alerts when a category budget nears or exceeds its limit" },
            )
            manager.createNotificationChannel(
                NotificationChannel(TRANSACTION_CHANNEL_ID, "Unusual transactions", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = "Alerts for individually large synced transactions" },
            )
        }
    }

    fun notifyBudgetThreshold(
        categoryId: Long,
        categoryName: String,
        fractionUsed: Float,
        thresholdPercent: Int,
        pacingMessage: String? = null,
    ) {
        if (!canPostNotifications()) return

        val overBudget = fractionUsed >= 1f
        val title = if (overBudget) "$categoryName budget exceeded" else "$categoryName budget at $thresholdPercent%"
        val baseText = if (overBudget) {
            "You've spent over your $categoryName budget for this month."
        } else {
            "You've used $thresholdPercent% of your $categoryName budget for this month."
        }
        val text = if (pacingMessage != null) "$baseText $pacingMessage" else baseText

        val notification = NotificationCompat.Builder(context, BUDGET_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(categoryId.toInt(), notification)
    }

    fun notifyUnusualTransaction(transaction: TransactionEntity) {
        if (!canPostNotifications()) return

        val label = transaction.merchantName ?: transaction.description
        val notification = NotificationCompat.Builder(context, TRANSACTION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Large transaction: ${transaction.amountCents.centsToCurrencyString()}")
            .setContentText(label)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(transaction.id.hashCode(), notification)
    }

    private fun canPostNotifications(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
}
