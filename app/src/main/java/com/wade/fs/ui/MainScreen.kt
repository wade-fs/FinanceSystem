// ui/MainScreen.kt
package com.wade.fs.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.wade.fs.ui.macro.MacroDashboardScreen
import com.wade.fs.ui.overview.OverviewScreen
import com.wade.fs.ui.stocks.StocksScreen
import com.wade.fs.ui.settings.SettingsScreen

sealed class Tab(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    object Overview  : Tab("overview",  "總覽",   Icons.Default.Home)
    object Macro     : Tab("macro",     "總經",   Icons.AutoMirrored.Filled.TrendingUp)
    object Stocks    : Tab("stocks",    "個股",   Icons.Default.BarChart)
    object Settings  : Tab("settings",  "設定",   Icons.Default.Settings)
}

val TABS = listOf(Tab.Overview, Tab.Macro, Tab.Stocks, Tab.Settings)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen() {
    val navController = rememberNavController()
    val navBackStack by navController.currentBackStackEntryAsState()
    val currentDest = navBackStack?.destination

    Scaffold(
        bottomBar = {
            NavigationBar {
                TABS.forEach { tab ->
                    NavigationBarItem(
                        icon    = { Icon(tab.icon, contentDescription = tab.label) },
                        label   = { Text(tab.label) },
                        selected = currentDest?.hierarchy?.any { it.route == tab.route } == true,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Tab.Overview.route,
            modifier = Modifier.padding(padding),
        ) {
            composable(Tab.Overview.route)  { OverviewScreen(navController) }
            composable(Tab.Macro.route)     { MacroDashboardScreen() }
            composable(Tab.Stocks.route)    { StocksScreen(navController) }
            composable(Tab.Settings.route)  { SettingsScreen() }
            composable("company/{country}/{ticker}") { back ->
                val country = back.arguments?.getString("country") ?: "TW"
                val ticker  = back.arguments?.getString("ticker") ?: ""
                com.wade.fs.ui.stocks.CompanyDetailScreen(ticker, country)
            }
        }
    }
}
