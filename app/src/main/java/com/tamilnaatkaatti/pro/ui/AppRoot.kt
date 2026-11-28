package com.tamilnaatkaatti.pro.ui

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel as composeViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tamilnaatkaatti.pro.data.prefs.AppSettings
import com.tamilnaatkaatti.pro.TamilNaatkaattiApp
import com.tamilnaatkaatti.pro.engine.panchangam.Label
import com.tamilnaatkaatti.pro.ui.astro.AstroGuideScreen
import com.tamilnaatkaatti.pro.ui.astro.AstroHubScreen
import com.tamilnaatkaatti.pro.ui.astro.AstroRoutes
import com.tamilnaatkaatti.pro.ui.astro.AstroViewModel
import com.tamilnaatkaatti.pro.ui.astro.GuruPeyarchiScreen
import com.tamilnaatkaatti.pro.ui.astro.PoruthamScreen
import com.tamilnaatkaatti.pro.ui.astro.RasipalanScreen
import com.tamilnaatkaatti.pro.ui.daily.DailyScreen
import com.tamilnaatkaatti.pro.ui.i18n.LocalLanguage
import com.tamilnaatkaatti.pro.ui.i18n.S
import com.tamilnaatkaatti.pro.ui.i18n.tr
import com.tamilnaatkaatti.pro.ui.monthly.MonthlyScreen
import com.tamilnaatkaatti.pro.ui.settings.SettingsScreen
import com.tamilnaatkaatti.pro.ui.i18n.TS
import com.tamilnaatkaatti.pro.ui.tools.AgeScreen
import com.tamilnaatkaatti.pro.ui.tools.BackupScreen
import com.tamilnaatkaatti.pro.ui.tools.BackupViewModel
import com.tamilnaatkaatti.pro.ui.tools.ChitDetailScreen
import com.tamilnaatkaatti.pro.ui.tools.ChitListScreen
import com.tamilnaatkaatti.pro.ui.tools.ChitViewModel
import com.tamilnaatkaatti.pro.ui.tools.ExpiryScreen
import com.tamilnaatkaatti.pro.ui.tools.ExpiryViewModel
import com.tamilnaatkaatti.pro.ui.tools.InvoiceEditScreen
import com.tamilnaatkaatti.pro.ui.tools.InvoiceListScreen
import com.tamilnaatkaatti.pro.ui.tools.InvoiceViewModel
import com.tamilnaatkaatti.pro.ui.tools.MoiDetailScreen
import com.tamilnaatkaatti.pro.ui.tools.MoiListScreen
import com.tamilnaatkaatti.pro.ui.tools.MoiViewModel
import com.tamilnaatkaatti.pro.ui.tools.NotesScreen
import com.tamilnaatkaatti.pro.ui.tools.NotesViewModel
import com.tamilnaatkaatti.pro.ui.tools.SoundsScreen
import com.tamilnaatkaatti.pro.ui.tools.SoundsViewModel
import com.tamilnaatkaatti.pro.ui.tools.ToolRoutes
import com.tamilnaatkaatti.pro.ui.tools.ToolsHubScreen
import com.tamilnaatkaatti.pro.ui.tools.WaterScreen
import com.tamilnaatkaatti.pro.ui.tools.WaterViewModel
import com.tamilnaatkaatti.pro.ui.tools.lambdaFactory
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
    Tab(AstroRoutes.HUB, S.astrology, Icons.Filled.Star),
    Tab(ToolRoutes.HUB, TS.tools, Icons.Filled.Build),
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
    val container = (LocalContext.current.applicationContext as TamilNaatkaattiApp).container
    val astroViewModel: AstroViewModel = composeViewModel(factory = AstroViewModel.factory(container))
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    // Tool ViewModels live as long as the screen host, so list and detail screens share one.
    val moiVm: MoiViewModel = composeViewModel(factory = lambdaFactory { MoiViewModel(container) })
    val chitVm: ChitViewModel = composeViewModel(factory = lambdaFactory { ChitViewModel(container) })
    val invoiceVm: InvoiceViewModel = composeViewModel(factory = lambdaFactory { InvoiceViewModel(container) })
    val expiryVm: ExpiryViewModel = composeViewModel(factory = lambdaFactory { ExpiryViewModel(container) })
    val waterVm: WaterViewModel = composeViewModel(factory = lambdaFactory { WaterViewModel(container) })
    val notesVm: NotesViewModel = composeViewModel(factory = lambdaFactory { NotesViewModel(container) })
    val soundsVm: SoundsViewModel = composeViewModel(factory = lambdaFactory { SoundsViewModel() })
    val backupVm: BackupViewModel = composeViewModel(factory = lambdaFactory { BackupViewModel(container) })
    val back: () -> Unit = { navController.popBackStack() }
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
            composable(Routes.DAILY) {
                DailyScreen(viewModel, settings, onOpenNotes = { date ->
                    notesVm.date.value = date
                    notesVm.showAll.value = false
                    navController.navigate(ToolRoutes.NOTES)
                })
            }
            composable(Routes.MONTHLY) {
                MonthlyScreen(viewModel, settings, onOpenDay = { date ->
                    viewModel.selectDate(date)
                    navController.navigateToTab(Routes.DAILY)
                })
            }
            composable(AstroRoutes.HUB) { AstroHubScreen(onOpen = { navController.navigate(it) }) }
            composable(AstroRoutes.RASIPALAN) {
                RasipalanScreen(
                    astroViewModel, settings, selectedDate,
                    onPickRasi = { viewModel.setMyRasi(it) },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AstroRoutes.GURU) { GuruPeyarchiScreen(astroViewModel, settings, onBack = { navController.popBackStack() }) }
            composable(AstroRoutes.PORUTHAM) { PoruthamScreen(astroViewModel, onBack = { navController.popBackStack() }) }
            composable(AstroRoutes.GUIDE) { AstroGuideScreen(astroViewModel, onBack = { navController.popBackStack() }) }
            composable(ToolRoutes.HUB) { ToolsHubScreen(onOpen = { navController.navigate(it) }) }
            composable(ToolRoutes.MOI) { MoiListScreen(moiVm, onOpen = { navController.navigate(ToolRoutes.MOI_DETAIL) }, onBack = back) }
            composable(ToolRoutes.MOI_DETAIL) { MoiDetailScreen(moiVm, onBack = back) }
            composable(ToolRoutes.CHIT) { ChitListScreen(chitVm, onOpen = { navController.navigate(ToolRoutes.CHIT_DETAIL) }, onBack = back) }
            composable(ToolRoutes.CHIT_DETAIL) { ChitDetailScreen(chitVm, onBack = back) }
            composable(ToolRoutes.INVOICE) { InvoiceListScreen(invoiceVm, onOpen = { navController.navigate(ToolRoutes.INVOICE_EDIT) }, onBack = back) }
            composable(ToolRoutes.INVOICE_EDIT) { InvoiceEditScreen(invoiceVm, onBack = back) }
            composable(ToolRoutes.AGE) { AgeScreen(onBack = back) }
            composable(ToolRoutes.EXPIRY) { ExpiryScreen(expiryVm, settings, onBack = back) }
            composable(ToolRoutes.WATER) { WaterScreen(waterVm, settings, onBack = back) }
            composable(ToolRoutes.NOTES) { NotesScreen(notesVm, onBack = back) }
            composable(ToolRoutes.SOUNDS) { SoundsScreen(soundsVm, onBack = back) }
            composable(ToolRoutes.BACKUP) { BackupScreen(backupVm, onBack = back) }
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
                selected = route == tab.route || (route?.startsWith(tab.route + "/") == true),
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
