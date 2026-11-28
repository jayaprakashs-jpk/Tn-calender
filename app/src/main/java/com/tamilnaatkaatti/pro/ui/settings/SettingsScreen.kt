package com.tamilnaatkaatti.pro.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.tamilnaatkaatti.pro.ui.astro.RasiPicker
import com.tamilnaatkaatti.pro.ui.i18n.LocalLanguage
import com.tamilnaatkaatti.pro.ui.common.Fmt
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tamilnaatkaatti.pro.BuildConfig
import com.tamilnaatkaatti.pro.data.prefs.AppLanguage
import com.tamilnaatkaatti.pro.data.prefs.AppSettings
import com.tamilnaatkaatti.pro.data.prefs.ThemeChoice
import com.tamilnaatkaatti.pro.data.repo.HolidayRepository
import com.tamilnaatkaatti.pro.engine.panchangam.KalamMode
import com.tamilnaatkaatti.pro.engine.panchangam.Label
import com.tamilnaatkaatti.pro.engine.panchangam.Locations
import com.tamilnaatkaatti.pro.ui.MainViewModel
import com.tamilnaatkaatti.pro.ui.common.InfoCard
import com.tamilnaatkaatti.pro.ui.common.InfoRow
import com.tamilnaatkaatti.pro.ui.common.RadioRow
import com.tamilnaatkaatti.pro.ui.i18n.S
import com.tamilnaatkaatti.pro.ui.i18n.tr
import com.tamilnaatkaatti.pro.ui.theme.sheetPalette

private val themeLabels: Map<ThemeChoice, Label> = mapOf(
    ThemeChoice.TRADITIONAL_RED_GOLD to S.themeRedGold,
    ThemeChoice.TEMPLE_SAFFRON to S.themeSaffron,
    ThemeChoice.DARK to S.themeDark,
    ThemeChoice.CLEAN_GREEN to S.themeGreen,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: MainViewModel, settings: AppSettings) {
    val holidayInfo by viewModel.holidayInfo.collectAsStateWithLifecycle()
    var showLocations by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var permissionDenied by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val lang = LocalLanguage.current
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionDenied = !granted
        if (granted) viewModel.setDailyNotification(true, settings.notificationHour, settings.notificationMinute)
    }
    fun turnOnNotifications() {
        val needsAsk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsAsk) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else viewModel.setDailyNotification(true, settings.notificationHour, settings.notificationMinute)
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                title = { Text(tr(S.settings), fontWeight = FontWeight.Bold) },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                InfoCard(tr(S.language)) {
                    RadioRow(settings.language == AppLanguage.TAMIL, "தமிழ் (Tamil)", { viewModel.setLanguage(AppLanguage.TAMIL) })
                    RadioRow(settings.language == AppLanguage.ENGLISH, "English (ஆங்கிலம்)", { viewModel.setLanguage(AppLanguage.ENGLISH) })
                }
            }
            item {
                InfoCard(tr(S.theme)) {
                    ThemeChoice.entries.forEach { choice ->
                        RadioRow(
                            selected = settings.theme == choice,
                            label = tr(themeLabels.getValue(choice)),
                            onClick = { viewModel.setTheme(choice) },
                            leading = { ThemeSwatch(choice) },
                        )
                    }
                }
            }
            item {
                InfoCard(tr(S.location)) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { showLocations = true }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            tr(Locations.byId(settings.locationId)),
                            modifier = Modifier.padding(start = 10.dp),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            item {
                InfoCard(tr(S.myRasi)) {
                    RasiPicker(settings.myRasi) { viewModel.setMyRasi(it) }
                }
            }
            item {
                InfoCard(tr(S.notifications)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(tr(S.notificationsSub), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.dailyNotification,
                            onCheckedChange = { on ->
                                if (on) turnOnNotifications()
                                else viewModel.setDailyNotification(false, settings.notificationHour, settings.notificationMinute)
                            },
                        )
                    }
                    val time = LocalTime.of(settings.notificationHour, settings.notificationMinute)
                        .atDate(LocalDate.now()).atZone(ZoneId.systemDefault())
                    InfoRow(tr(S.notificationTime), Fmt.time(time, lang), emphasize = true)
                    TextButton(onClick = { showTimePicker = true }) { Text(tr(S.changeTime)) }
                    if (permissionDenied) Text(tr(S.notificationDenied), color = MaterialTheme.colorScheme.error)
                }
            }
            item {
                InfoCard(tr(S.kalamMode)) {
                    RadioRow(settings.kalamMode == KalamMode.TRADITIONAL, tr(S.modeTraditional), { viewModel.setKalamMode(KalamMode.TRADITIONAL) })
                    RadioRow(settings.kalamMode == KalamMode.SUNRISE_BASED, tr(S.modeSunrise), { viewModel.setKalamMode(KalamMode.SUNRISE_BASED) })
                }
            }
            item {
                InfoCard(tr(S.about)) {
                    Text(tr(S.aboutOffline), style = MaterialTheme.typography.bodyMedium)
                    if (viewModel.isProUnlocked) {
                        Text(tr(S.proUnlocked), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(tr(S.engineNote), style = MaterialTheme.typography.bodySmall)
                    InfoRow(tr(S.holidayCount), "${holidayInfo.eventCount} (${HolidayRepository.FILE_NAME})")
                    holidayInfo.error?.let { InfoRow(tr(S.holidayFileError), it, MaterialTheme.colorScheme.error) }
                    InfoRow("Version", BuildConfig.VERSION_NAME)
                }
            }
        }
    }

    if (showTimePicker) {
        val state = rememberTimePickerState(initialHour = settings.notificationHour, initialMinute = settings.notificationMinute, is24Hour = false)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setDailyNotification(settings.dailyNotification, state.hour, state.minute)
                    showTimePicker = false
                }) { Text(tr(S.ok)) }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text(tr(S.cancel)) } },
            title = { Text(tr(S.notificationTime)) },
            text = { TimePicker(state = state) },
        )
    }

    if (showLocations) {
        AlertDialog(
            onDismissRequest = { showLocations = false },
            confirmButton = { TextButton(onClick = { showLocations = false }) { Text(tr(S.cancel)) } },
            title = { Text(tr(S.location)) },
            text = {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(Locations.ALL, key = { it.id }) { loc ->
                        RadioRow(
                            selected = loc.id == settings.locationId,
                            label = tr(loc),
                            onClick = {
                                viewModel.setLocation(loc.id)
                                showLocations = false
                            },
                        )
                    }
                }
            },
        )
    }
}

@Composable
private fun ThemeSwatch(choice: ThemeChoice) {
    val pal = choice.sheetPalette()
    Box(
        Modifier
            .size(28.dp)
            .background(pal.header, CircleShape)
            .border(3.dp, pal.accent, CircleShape),
    )
}
