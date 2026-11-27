package com.tamilnaatkaatti.pro.ui

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tamilnaatkaatti.pro.data.prefs.AppSettings
import com.tamilnaatkaatti.pro.engine.panchangam.Label
import com.tamilnaatkaatti.pro.ui.daily.DailyScreen
import com.tamilnaatkaatti.pro.ui.i18n.LocalLanguage
import com.tamilnaatkaatti.pro.ui.i18n.S
import com.tamilnaatkaatti.pro.ui.i18n.tr
import com.tamilnaatkaatti.pro.ui.monthly.MonthlyScreen
import com.tamilnaatkaatti.pro.ui.settings.SettingsScreen
import com.tamilnaatkaatti.pro.ui.theme.TamilNaatkaattiTheme
import com.tamilnaatkaatti.pro.ui.theme.isDark

object Routes {
    const val DAILY = "daily"
    const val MONTHLY = "monthly"
    const val SETTINGS = "settings"
}

private data class Tab(val route: String, val label: Label, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.DAILY, S.daily, Icons.Filled.Home),
    Tab(Routes.MONTHLY, S.monthly, Icons.Filled.DateRange),
    Tab(Routes.SETTINGS, S.settings, Icons.Filled.Settings),
)

@Composable
fun AppRoot(viewModel: MainViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val current = settings
    if (current == null) {
        Box(Modifier.fillMaxSize())
        return
    }
    TamilNaatkaattiTheme(current.theme) {
        CompositionLocalProvider(LocalLanguage provides current.language) {
            SystemBarIcons(darkTheme = current.theme.isDark)
            AppScaffold(viewModel, current)
        }
    }
}

@Composable
private fun SystemBarIcons(darkTheme: Boolean) {
    val view = LocalView.current
    val topBarIsLight = MaterialTheme.colorScheme.primary.luminance() > 0.5f
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = topBarIsLight
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }
}

@Composable
private fun AppScaffold(viewModel: MainViewModel, settings: AppSettings) {
    val navController = rememberNavController()
    Scaffold(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = { BottomBar(navController) },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.DAILY,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.DAILY) { DailyScreen(viewModel, settings) }
            composable(Routes.MONTHLY) {
                MonthlyScreen(viewModel, settings, onOpenDay = { date ->
                    viewModel.selectDate(date)
                    navController.navigateToTab(Routes.DAILY)
                })
            }
            composable(Routes.SETTINGS) { SettingsScreen(viewModel, settings) }
        }
    }
}

@Composable
private fun BottomBar(navController: NavHostController) {
    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    NavigationBar {
        tabs.forEach { tab ->
            NavigationBarItem(
                selected = route == tab.route,
                onClick = { navController.navigateToTab(tab.route) },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(tr(tab.label)) },
            )
        }
    }
}

private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
