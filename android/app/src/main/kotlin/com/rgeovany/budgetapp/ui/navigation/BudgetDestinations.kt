package com.rgeovany.budgetapp.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.ui.graphics.vector.ImageVector

sealed class BudgetDestination(val route: String, val label: String, val icon: ImageVector) {
    data object Dashboard : BudgetDestination("dashboard", "Dashboard", Icons.Filled.AccountBalanceWallet)
    data object Transactions : BudgetDestination("transactions", "Transactions", Icons.Filled.Receipt)
    data object Stats : BudgetDestination("stats", "Stats", Icons.Filled.BarChart)
    data object Goals : BudgetDestination("goals", "Goals", Icons.Filled.Flag)
}

/** Not part of the bottom nav — reached from Dashboard actions. */
object SecondaryRoutes {
    const val CATEGORIES = "categories"
    const val ADD_TRANSACTION = "add_transaction"
    const val EDIT_TRANSACTION = "edit_transaction/{transactionId}"
    const val LINK_ACCOUNT = "link_account"
    const val SETTINGS = "settings"
    const val ACCOUNTS = "accounts"

    fun editTransaction(transactionId: String) = "edit_transaction/$transactionId"
}

val bottomNavDestinations = listOf(
    BudgetDestination.Dashboard,
    BudgetDestination.Transactions,
    BudgetDestination.Stats,
    BudgetDestination.Goals,
)
