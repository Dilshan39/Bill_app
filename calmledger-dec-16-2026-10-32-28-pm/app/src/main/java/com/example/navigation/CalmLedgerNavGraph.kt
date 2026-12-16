package com.example.navigation

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.CalmLedgerErrorState
import com.example.ui.components.CalmLedgerLoadingState
import com.example.ui.screens.BillsScreen
import com.example.ui.screens.DailySavingPlannerScreen
import com.example.ui.screens.DebtsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionHistoryScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.CalmLedgerTheme
import com.example.viewmodel.AppEntryState
import com.example.viewmodel.AppEntryViewModel
import com.example.viewmodel.BillsViewModel
import com.example.viewmodel.CalmLedgerViewModelFactory
import com.example.viewmodel.DailySavingPlannerViewModel
import com.example.viewmodel.DebtsViewModel
import com.example.viewmodel.HomeViewModel
import com.example.viewmodel.InsightsViewModel
import com.example.viewmodel.SettingsViewModel
import com.example.viewmodel.TransactionsViewModel
import com.example.viewmodel.WelcomeViewModel

@Composable
fun CalmLedgerAppRoot(
  viewModelFactory: CalmLedgerViewModelFactory,
  modifier: Modifier = Modifier,
) {
  val entryViewModel: AppEntryViewModel = viewModel(factory = viewModelFactory)
  val entryState by entryViewModel.entryState.collectAsStateWithLifecycle()
  val themeMode by entryViewModel.themeMode.collectAsStateWithLifecycle()

  CalmLedgerTheme(themeMode = themeMode) {
    Surface(
      modifier = modifier.fillMaxSize(),
      color = MaterialTheme.colorScheme.background,
    ) {
      when (val state = entryState) {
        AppEntryState.Loading -> CalmLedgerLoadingState(modifier = Modifier.fillMaxSize())
        is AppEntryState.Error ->
          CalmLedgerErrorState(message = state.message, modifier = Modifier.fillMaxSize())
        AppEntryState.ShowWelcome -> {
          val welcomeViewModel: WelcomeViewModel = viewModel(factory = viewModelFactory)
          WelcomeScreen(
            viewModel = welcomeViewModel,
            onContinueLocal = {
              // Entry state reacts automatically to DataStore preference update.
            },
            modifier = Modifier.fillMaxSize(),
          )
        }
        AppEntryState.ShowMainApp -> {
          CalmLedgerMainScaffold(
            viewModelFactory = viewModelFactory,
            modifier = Modifier.fillMaxSize(),
          )
        }
      }
    }
  }
}

@Composable
fun CalmLedgerMainScaffold(
  viewModelFactory: CalmLedgerViewModelFactory,
  modifier: Modifier = Modifier,
) {
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination
  val destinations = MainNavDestination.entries

  val navigateToTab: (MainNavDestination) -> Unit = { destination ->
    navController.navigate(destination.route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  val itemColors =
    NavigationBarItemDefaults.colors(
      selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
      selectedTextColor = MaterialTheme.colorScheme.primary,
      indicatorColor = MaterialTheme.colorScheme.primaryContainer,
      unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
      unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

  val railColors =
    NavigationRailItemDefaults.colors(
      selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
      selectedTextColor = MaterialTheme.colorScheme.primary,
      indicatorColor = MaterialTheme.colorScheme.primaryContainer,
      unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
      unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp

    if (useNavigationRail) {
      Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
      ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.testTag("main_navigation_rail"),
          ) {
            destinations.forEach { destination ->
              val selected =
                currentDestination?.hierarchy?.any { it.route == destination.route } == true
              val iconScale by
                animateFloatAsState(
                  targetValue = if (selected) 1.12f else 1f,
                  animationSpec =
                    spring(
                      dampingRatio = Spring.DampingRatioMediumBouncy,
                      stiffness = Spring.StiffnessMedium,
                    ),
                  label = "rail_icon_scale_${destination.route}",
                )
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTab(destination) },
                colors = railColors,
                icon = {
                  Icon(
                    imageVector =
                      if (selected) destination.selectedIcon else destination.unselectedIcon,
                    contentDescription = stringResource(destination.labelRes),
                    modifier =
                      Modifier.graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                      },
                  )
                },
                label = {
                  Text(
                    text = stringResource(destination.labelRes),
                    style =
                      MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                      ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
                modifier = Modifier.testTag(destination.testTag),
              )
            }
          }
          Box(modifier = Modifier.weight(1f).fillMaxSize()) {
            CalmLedgerNavHost(
              navController = navController,
              viewModelFactory = viewModelFactory,
            )
          }
        }
      }
    } else {
      Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
          Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 6.dp,
          ) {
            Box {
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                windowInsets = WindowInsets.navigationBars,
                tonalElevation = 0.dp,
                modifier = Modifier.testTag("main_navigation_bar"),
              ) {
                destinations.forEach { destination ->
                  val selected =
                    currentDestination?.hierarchy?.any { it.route == destination.route } == true
                  val iconScale by
                    animateFloatAsState(
                      targetValue = if (selected) 1.12f else 1f,
                      animationSpec =
                        spring(
                          dampingRatio = Spring.DampingRatioMediumBouncy,
                          stiffness = Spring.StiffnessMedium,
                        ),
                      label = "bar_icon_scale_${destination.route}",
                    )
                  NavigationBarItem(
                    selected = selected,
                    onClick = { navigateToTab(destination) },
                    colors = itemColors,
                    icon = {
                      Icon(
                        imageVector =
                          if (selected) destination.selectedIcon else destination.unselectedIcon,
                        contentDescription = stringResource(destination.labelRes),
                        modifier =
                          Modifier.graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                          },
                      )
                    },
                    label = {
                      Text(
                        text = stringResource(destination.labelRes),
                        style =
                          MaterialTheme.typography.labelSmall.copy(
                            fontWeight =
                              if (selected) FontWeight.SemiBold else FontWeight.Medium
                          ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    },
                    modifier = Modifier.testTag(destination.testTag),
                  )
                }
              }
            }
          }
        },
      ) { innerPadding ->
        CalmLedgerNavHost(
          navController = navController,
          viewModelFactory = viewModelFactory,
          modifier = Modifier.padding(innerPadding),
        )
      }
    }
  }
}

@Composable
private fun CalmLedgerNavHost(
  navController: androidx.navigation.NavHostController,
  viewModelFactory: CalmLedgerViewModelFactory,
  modifier: Modifier = Modifier,
) {
  NavHost(
    navController = navController,
    startDestination = CalmLedgerRoutes.HOME,
    modifier = modifier.fillMaxSize(),
    enterTransition = { fadeIn(animationSpec = tween(240)) },
    exitTransition = { fadeOut(animationSpec = tween(200)) },
    popEnterTransition = { fadeIn(animationSpec = tween(240)) },
    popExitTransition = { fadeOut(animationSpec = tween(200)) },
  ) {
    composable(CalmLedgerRoutes.HOME) {
      val homeViewModel: HomeViewModel = viewModel(factory = viewModelFactory)
      HomeScreen(
        viewModel = homeViewModel,
        onOpenDailySavingPlanner = {
          navController.navigate(CalmLedgerRoutes.DAILY_SAVINGS) { launchSingleTop = true }
        },
        onOpenTransactionHistory = {
          navController.navigate(CalmLedgerRoutes.TRANSACTIONS) { launchSingleTop = true }
        },
      )
    }
    composable(CalmLedgerRoutes.BILLS) {
      val billsViewModel: BillsViewModel = viewModel(factory = viewModelFactory)
      BillsScreen(
        viewModel = billsViewModel,
        onOpenTransactionHistory = {
          navController.navigate(CalmLedgerRoutes.TRANSACTIONS) { launchSingleTop = true }
        },
      )
    }
    composable(CalmLedgerRoutes.DEBTS) {
      val debtsViewModel: DebtsViewModel = viewModel(factory = viewModelFactory)
      DebtsScreen(
        viewModel = debtsViewModel,
        onOpenTransactionHistory = {
          navController.navigate(CalmLedgerRoutes.TRANSACTIONS) { launchSingleTop = true }
        },
      )
    }
    composable(CalmLedgerRoutes.INSIGHTS) {
      val insightsViewModel: InsightsViewModel = viewModel(factory = viewModelFactory)
      InsightsScreen(
        viewModel = insightsViewModel,
        onOpenDailySavingPlanner = {
          navController.navigate(CalmLedgerRoutes.DAILY_SAVINGS) { launchSingleTop = true }
        },
        onOpenTransactionHistory = {
          navController.navigate(CalmLedgerRoutes.TRANSACTIONS) { launchSingleTop = true }
        },
      )
    }
    composable(CalmLedgerRoutes.SETTINGS) {
      val settingsViewModel: SettingsViewModel = viewModel(factory = viewModelFactory)
      SettingsScreen(viewModel = settingsViewModel)
    }
    composable(CalmLedgerRoutes.TRANSACTIONS) {
      val transactionsViewModel: TransactionsViewModel = viewModel(factory = viewModelFactory)
      TransactionHistoryScreen(
        viewModel = transactionsViewModel,
        onNavigateBack = { navController.popBackStack() },
      )
    }
    composable(CalmLedgerRoutes.DAILY_SAVINGS) {
      val dailySavingPlannerViewModel: DailySavingPlannerViewModel =
        viewModel(factory = viewModelFactory)
      DailySavingPlannerScreen(
        viewModel = dailySavingPlannerViewModel,
        onNavigateBack = { navController.popBackStack() },
      )
    }
  }
}
