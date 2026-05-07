package com.hastakala.shop.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.hastakala.shop.ui.components.BottomNav
import com.hastakala.shop.ui.components.TopBar
import com.hastakala.shop.ui.navigation.Routes
import com.hastakala.shop.ui.screens.*
import com.hastakala.shop.viewmodel.MainViewModel

@Composable
fun HastaKalaApp() {
    val nav = rememberNavController()
    val vm: MainViewModel = viewModel()
    val backstack by nav.currentBackStackEntryAsState()
    val current = backstack?.destination?.route ?: Routes.DASHBOARD

    Scaffold(
        topBar = { TopBar() },
        bottomBar = {
            BottomNav(current) { route ->
                if (route != current) nav.navigate(route) {
                    popUpTo(Routes.DASHBOARD) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.DASHBOARD,
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 8 } },
            exitTransition = { fadeOut(tween(180)) },
            popEnterTransition = { fadeIn(tween(220)) },
            popExitTransition = { fadeOut(tween(180)) },
        ) {
            composable(Routes.DASHBOARD) {
                DashboardScreen(vm,
                    onAddSale = { nav.navigate(Routes.ADD_SALE) },
                    onAnalytics = { nav.navigate(Routes.ANALYTICS) },
                    onHistory = { nav.navigate(Routes.HISTORY) })
            }
            composable(Routes.ADD_SALE) { QuickBillScreen(vm) }
            composable(Routes.HISTORY) { HistoryScreen(vm) }
            composable(Routes.ANALYTICS) { AnalyticsScreen(vm) }
            composable(Routes.STOCK) { StockScreen(vm) }
        }
    }
}
