package com.example.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

object CalmLedgerRoutes {
  const val WELCOME = "welcome"
  const val HOME = "home"
  const val BILLS = "bills"
  const val DEBTS = "debts"
  const val INSIGHTS = "insights"
  const val SETTINGS = "settings"
  const val TRANSACTIONS = "transactions"
  const val DAILY_SAVINGS = "daily_savings"
}

enum class MainNavDestination(
  val route: String,
  @StringRes val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  HOME(
    route = CalmLedgerRoutes.HOME,
    labelRes = R.string.nav_home,
    selectedIcon = Icons.Filled.Home,
    unselectedIcon = Icons.Outlined.Home,
    testTag = "nav_tab_home",
  ),
  BILLS(
    route = CalmLedgerRoutes.BILLS,
    labelRes = R.string.nav_bills,
    selectedIcon = Icons.Filled.ReceiptLong,
    unselectedIcon = Icons.Outlined.ReceiptLong,
    testTag = "nav_tab_bills",
  ),
  DEBTS(
    route = CalmLedgerRoutes.DEBTS,
    labelRes = R.string.nav_debts,
    selectedIcon = Icons.Filled.AccountBalanceWallet,
    unselectedIcon = Icons.Outlined.AccountBalanceWallet,
    testTag = "nav_tab_debts",
  ),
  INSIGHTS(
    route = CalmLedgerRoutes.INSIGHTS,
    labelRes = R.string.nav_insights,
    selectedIcon = Icons.Filled.Insights,
    unselectedIcon = Icons.Outlined.Insights,
    testTag = "nav_tab_insights",
  ),
  SETTINGS(
    route = CalmLedgerRoutes.SETTINGS,
    labelRes = R.string.nav_settings,
    selectedIcon = Icons.Filled.Settings,
    unselectedIcon = Icons.Outlined.Settings,
    testTag = "nav_tab_settings",
  ),
}
