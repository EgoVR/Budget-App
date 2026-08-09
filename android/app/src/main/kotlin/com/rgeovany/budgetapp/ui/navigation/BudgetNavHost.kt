package com.rgeovany.budgetapp.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.rgeovany.budgetapp.ui.accounts.AccountsScreen
import com.rgeovany.budgetapp.ui.categories.CategoriesScreen
import com.rgeovany.budgetapp.ui.dashboard.DashboardScreen
import com.rgeovany.budgetapp.ui.goals.GoalsScreen
import com.rgeovany.budgetapp.ui.link.LinkAccountScreen
import com.rgeovany.budgetapp.ui.settings.SettingsScreen
import com.rgeovany.budgetapp.ui.stats.StatsScreen
import com.rgeovany.budgetapp.ui.transactions.AddTransactionScreen
import com.rgeovany.budgetapp.ui.transactions.TransactionsScreen
import kotlinx.coroutines.launch

@Composable
fun BudgetNavHost() {
    val navController = rememberNavController()
    val dashboardListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        bottomBar = {
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = backStackEntry?.destination

            NavigationBar {
                bottomNavDestinations.forEach { destination ->
                    val selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (selected && destination == BudgetDestination.Dashboard) {
                                // Already on Dashboard — re-tapping the tab scrolls back to top instead of no-op'ing.
                                coroutineScope.launch { dashboardListState.animateScrollToItem(0) }
                            } else {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = { Icon(destination.icon, contentDescription = destination.label) },
                        label = { Text(destination.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BudgetDestination.Dashboard.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(BudgetDestination.Dashboard.route) {
                DashboardScreen(
                    onAddTransaction = { navController.navigate(SecondaryRoutes.ADD_TRANSACTION) },
                    onManageCategories = { navController.navigate(SecondaryRoutes.CATEGORIES) },
                    onLinkAccount = { navController.navigate(SecondaryRoutes.LINK_ACCOUNT) },
                    onSettings = { navController.navigate(SecondaryRoutes.SETTINGS) },
                    onManageAccounts = { navController.navigate(SecondaryRoutes.ACCOUNTS) },
                    listState = dashboardListState,
                )
            }
            composable(BudgetDestination.Transactions.route) {
                TransactionsScreen(
                    onAddTransaction = { navController.navigate(SecondaryRoutes.ADD_TRANSACTION) },
                    onEditTransaction = { id -> navController.navigate(SecondaryRoutes.editTransaction(id)) },
                )
            }
            composable(BudgetDestination.Stats.route) {
                StatsScreen()
            }
            composable(BudgetDestination.Goals.route) {
                GoalsScreen()
            }
            composable(SecondaryRoutes.ADD_TRANSACTION) {
                AddTransactionScreen(onDone = { navController.popBackStack() })
            }
            composable(
                route = SecondaryRoutes.EDIT_TRANSACTION,
                arguments = listOf(navArgument("transactionId") { type = NavType.StringType }),
            ) {
                AddTransactionScreen(onDone = { navController.popBackStack() })
            }
            composable(SecondaryRoutes.CATEGORIES) {
                CategoriesScreen()
            }
            composable(SecondaryRoutes.LINK_ACCOUNT) {
                LinkAccountScreen(onDone = { navController.popBackStack() })
            }
            composable(SecondaryRoutes.SETTINGS) {
                SettingsScreen()
            }
            composable(SecondaryRoutes.ACCOUNTS) {
                AccountsScreen()
            }
        }
    }
}
