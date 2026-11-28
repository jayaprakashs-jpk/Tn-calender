package com.tamilnaatkaatti.pro.ui.tools

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tamilnaatkaatti.pro.data.db.ExpiryCategory
import com.tamilnaatkaatti.pro.data.db.ExpiryItemEntity
import com.tamilnaatkaatti.pro.data.db.WaterLogEntity
import com.tamilnaatkaatti.pro.data.prefs.AppSettings
import com.tamilnaatkaatti.pro.di.AppContainer
import com.tamilnaatkaatti.pro.engine.panchangam.Label
import com.tamilnaatkaatti.pro.engine.tools.AgeCalculator
import com.tamilnaatkaatti.pro.notify.ToolScheduler
import com.tamilnaatkaatti.pro.ui.common.Fmt
import com.tamilnaatkaatti.pro.ui.common.InfoCard
import com.tamilnaatkaatti.pro.ui.common.InfoRow
import com.tamilnaatkaatti.pro.ui.i18n.LocalLanguage
import com.tamilnaatkaatti.pro.ui.i18n.TS
import com.tamilnaatkaatti.pro.ui.i18n.text
import com.tamilnaatkaatti.pro.ui.i18n.tr
import com.tamilnaatkaatti.pro.ui.theme.LocalSheetPalette
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------------- Age ----------------

private val WEEKDAYS = listOf(
    Label("திங்கள்", "Monday"), Label("செவ்வாய்", "Tuesday"), Label("புதன்", "Wednesday"), Label("வியாழன்", "Thursday"),
    Label("வெள்ளி", "Friday"), Label("சனி", "Saturday"), Label("ஞாயிறு", "Sunday"),
)

@Composable
fun AgeScreen(onBack: () -> Unit) {
    val lang = LocalLanguage.current
    var birth by remember { mutableStateOf(LocalDate.of(1990, 1, 1)) }
    var on by remember { mutableStateOf(LocalDate.now()) }
    var a by remember { mutableStateOf(LocalDate.of(1990, 1, 1)) }
    var b by remember { mutableStateOf(LocalDate.of(1995, 1, 1)) }

    ToolScaffold(tr(TS.age), onBack) {
        item {
            InfoCard(tr(TS.age)) {
                DateField(tr(TS.birthDate), birth, { birth = it })
                DateField(tr(TS.onDate), on, { on = it })
                if (birth.isAfter(on)) {
                    Text(tr(TS.required), color = MaterialTheme.colorScheme.error)
                } else {
                    val r = AgeCalculator.age(birth, on)
                    Text(
                        "${r.years} ${tr(TS.years)}, ${r.months} ${tr(TS.monthsWord)}, ${r.days} ${tr(TS.days)}",
                        style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                    )
                    InfoRow(tr(TS.totalMonths), "%,d".format(r.totalMonths))
                    InfoRow(tr(TS.totalWeeks), "%,d".format(r.totalWeeks))
                    InfoRow(tr(TS.totalDays), "%,d".format(r.totalDays))
                    InfoRow(tr(TS.bornOn), WEEKDAYS[r.birthWeekday.value - 1].text(lang))
                    InfoRow(tr(TS.nextBirthday), "${Fmt.longDate(r.nextBirthday, lang)} · ${r.daysToNextBirthday} ${tr(TS.daysLeft)}")
                }
            }
        }
        item {
            InfoCard(tr(TS.difference)) {
                DateField(tr(TS.personA), a, { a = it })
                DateField(tr(TS.personB), b, { b = it })
                val d = AgeCalculator.difference(a, b)
                Text(
                    "${d.years} ${tr(TS.years)}, ${d.months} ${tr(TS.monthsWord)}, ${d.days} ${tr(TS.days)}",
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                )
                InfoRow(tr(TS.totalDays), "%,d".format(d.totalDays))
                Text(
                    when {
                        d.totalDays == 0L -> tr(TS.sameDay)
                        d.olderIsFirst -> tr(TS.olderA)
                        else -> tr(TS.olderB)
                    },
                )
            }
        }
    }
}

// ---------------- Expiry ----------------

class ExpiryViewModel(private val container: AppContainer) : ViewModel() {
    private val dao get() = container.database.expiryDao()
    val items: StateFlow<List<ExpiryItemEntity>> = dao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun save(item: ExpiryItemEntity) = viewModelScope.launch {
        dao.upsert(item)
        if (container.settingsRepository.settingsOnce().expiryAlerts) ToolScheduler.scheduleExpiryCheck(container.appContext)
    }

    fun delete(item: ExpiryItemEntity) = viewModelScope.launch { dao.delete(item) }

    fun setAlerts(enabled: Boolean) = viewModelScope.launch {
        container.settingsRepository.setExpiryAlerts(enabled)
        if (enabled) ToolScheduler.scheduleExpiryCheck(container.appContext) else ToolScheduler.cancelExpiryCheck(container.appContext)
    }
}

private val CATEGORY_LABELS = mapOf(
    ExpiryCategory.MEDICINE to TS.medicine, ExpiryCategory.DOCUMENT to TS.document,
    ExpiryCategory.GROCERY to TS.grocery, ExpiryCategory.OTHER to TS.other,
)

@Composable
fun ExpiryScreen(vm: ExpiryViewModel, settings: AppSettings, onBack: () -> Unit) {
    val lang = LocalLanguage.current
    val pal = LocalSheetPalette.current
    val items by vm.items.collectAsState()
    var editing by remember { mutableStateOf<ExpiryItemEntity?>(null) }
    var deleting by remember { mutableStateOf<ExpiryItemEntity?>(null) }
    val today = LocalDate.now().toEpochDay()
    val askPermission = rememberNotificationPermission { vm.setAlerts(true) }

    ToolScaffold(tr(TS.expiry), onBack, onAdd = {
        editing = ExpiryItemEntity(name = "", expiryEpochDay = LocalDate.now().plusMonths(1).toEpochDay())
    }) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(tr(TS.expiryAlerts), modifier = Modifier.weight(1f))
                Switch(checked = settings.expiryAlerts, onCheckedChange = { on -> if (on) askPermission() else vm.setAlerts(false) })
            }
        }
        if (items.isEmpty()) item { EmptyState() }
        items(items, key = { it.id }) { item ->
            val left = item.expiryEpochDay - today
            val (status, color) = when {
                left < 0 -> tr(TS.expired) to pal.bad
                left == 0L -> tr(TS.expiresToday) to pal.bad
                left <= item.remindDaysBefore -> "$left ${tr(TS.daysToExpiry)}" to pal.accent
                else -> "$left ${tr(TS.daysToExpiry)}" to pal.good
            }
            InfoCard(item.name) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${CATEGORY_LABELS.getValue(item.category).text(lang)} · ${Fmt.longDate(LocalDate.ofEpochDay(item.expiryEpochDay), lang)}",
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { deleting = item }) { Icon(Icons.Filled.Delete, contentDescription = tr(TS.delete)) }
                }
                Text(status, color = color, fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = { editing = item }) { Text(tr(TS.edit)) }
            }
        }
    }

    editing?.let { e -> ExpiryDialog(e, onDismiss = { editing = null }, onSave = { vm.save(it); editing = null }) }
    deleting?.let { e -> ConfirmDeleteDialog(onDismiss = { deleting = null }, onConfirm = { vm.delete(e) }) }
}

@Composable
private fun ExpiryDialog(initial: ExpiryItemEntity, onDismiss: () -> Unit, onSave: (ExpiryItemEntity) -> Unit) {
    var name by remember { mutableStateOf(initial.name) }
    var category by remember { mutableStateOf(initial.category) }
    var date by remember { mutableStateOf(LocalDate.ofEpochDay(initial.expiryEpochDay)) }
    var remind by remember { mutableStateOf(initial.remindDaysBefore.toString()) }
    var notes by remember { mutableStateOf(initial.notes) }
    var showErrors by remember { mutableStateOf(false) }
    val remindDays = remind.toIntOrNull()?.takeIf { it in 0..365 }
    FormDialog(tr(TS.newItem), onDismiss, onSave = {
        showErrors = true
        if (name.isNotBlank() && remindDays != null) {
            onSave(initial.copy(name = name.trim(), category = category, expiryEpochDay = date.toEpochDay(), remindDaysBefore = remindDays, notes = notes.trim()))
        }
    }) {
        TextInput(tr(TS.itemName), name, { name = it }, isError = showErrors && name.isBlank())
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ExpiryCategory.entries.forEach { c ->
                FilterChip(selected = c == category, onClick = { category = c }, label = { Text(tr(CATEGORY_LABELS.getValue(c))) })
            }
        }
        DateField(tr(TS.expiryDate), date, { date = it })
        TextInput(tr(TS.remindBefore), remind, { remind = it }, keyboard = KeyboardType.Number, isError = showErrors && remindDays == null)
        TextInput(tr(TS.notes), notes, { notes = it }, singleLine = false)
    }
}

/** Asks for the Android 13+ notification permission, then runs [onGranted]. */
@Composable
fun rememberNotificationPermission(onGranted: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> if (granted) onGranted() }
    return {
        val needsAsk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsAsk) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) else onGranted()
    }
}

// ---------------- Water ----------------

class WaterViewModel(private val container: AppContainer) : ViewModel() {
    private val dao get() = container.database.waterDao()
    private val zone = ZoneId.systemDefault()
    private val dayStart = LocalDate.now().atStartOfDay(zone).toInstant().toEpochMilli()
    private val dayEnd = LocalDate.now().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1

    val today: StateFlow<List<WaterLogEntity>> = dao.observeBetween(dayStart, dayEnd)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun add(ml: Int) = viewModelScope.launch { dao.insert(WaterLogEntity(timestampMillis = System.currentTimeMillis(), amountMl = ml)) }
    fun delete(log: WaterLogEntity) = viewModelScope.launch { dao.delete(log) }

    fun setReminder(enabled: Boolean, interval: Int, start: Int, end: Int, goal: Int) = viewModelScope.launch {
        container.settingsRepository.setWater(enabled, interval, start, end, goal)
        if (enabled) ToolScheduler.scheduleWater(container.appContext, interval) else ToolScheduler.cancelWater(container.appContext)
    }
}

@Composable
fun WaterScreen(vm: WaterViewModel, settings: AppSettings, onBack: () -> Unit) {
    val pal = LocalSheetPalette.current
    val logs by vm.today.collectAsState()
    val total = logs.sumOf { it.amountMl }
    val s = settings
    val askPermission = rememberNotificationPermission {
        vm.setReminder(true, s.waterIntervalMinutes, s.waterStartHour, s.waterEndHour, s.waterGoalMl)
    }
    val timeFmt = remember { DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH) }

    ToolScaffold(tr(TS.water), onBack) {
        item {
            InfoCard(tr(TS.today)) {
                Text("$total / ${s.waterGoalMl} ${tr(TS.ml)}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                LinearProgressIndicator(
                    progress = { (total.toFloat() / s.waterGoalMl).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(100, 250, 500).forEach { ml -> Button(onClick = { vm.add(ml) }) { Text("+$ml") } }
                }
            }
        }
        item {
            InfoCard(tr(TS.remindMe)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr(TS.remindMe), modifier = Modifier.weight(1f))
                    Switch(checked = s.waterReminder, onCheckedChange = { on ->
                        if (on) askPermission() else vm.setReminder(false, s.waterIntervalMinutes, s.waterStartHour, s.waterEndHour, s.waterGoalMl)
                    })
                }
                Text(tr(TS.interval), style = MaterialTheme.typography.labelMedium)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(30, 45, 60, 90, 120).forEach { m ->
                        FilterChip(
                            selected = s.waterIntervalMinutes == m,
                            onClick = { vm.setReminder(s.waterReminder, m, s.waterStartHour, s.waterEndHour, s.waterGoalMl) },
                            label = { Text("$m") },
                        )
                    }
                }
                Stepper(tr(TS.fromHour), "%02d:00".format(s.waterStartHour),
                    { vm.setReminder(s.waterReminder, s.waterIntervalMinutes, (s.waterStartHour + 23) % 24, s.waterEndHour, s.waterGoalMl) },
                    { vm.setReminder(s.waterReminder, s.waterIntervalMinutes, (s.waterStartHour + 1) % 24, s.waterEndHour, s.waterGoalMl) })
                Stepper(tr(TS.toHour), "%02d:00".format(s.waterEndHour),
                    { vm.setReminder(s.waterReminder, s.waterIntervalMinutes, s.waterStartHour, (s.waterEndHour + 23) % 24, s.waterGoalMl) },
                    { vm.setReminder(s.waterReminder, s.waterIntervalMinutes, s.waterStartHour, (s.waterEndHour + 1) % 24, s.waterGoalMl) })
                Stepper(tr(TS.goal), "${s.waterGoalMl}",
                    { vm.setReminder(s.waterReminder, s.waterIntervalMinutes, s.waterStartHour, s.waterEndHour, s.waterGoalMl - 250) },
                    { vm.setReminder(s.waterReminder, s.waterIntervalMinutes, s.waterStartHour, s.waterEndHour, s.waterGoalMl + 250) })
                Text(tr(TS.waterNote), style = MaterialTheme.typography.bodySmall, color = pal.mutedInk)
            }
        }
        items(logs, key = { it.id }) { log ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(Instant.ofEpochMilli(log.timestampMillis).atZone(ZoneId.systemDefault()).format(timeFmt), modifier = Modifier.weight(1f))
                Text("${log.amountMl} ${tr(TS.ml)}", fontWeight = FontWeight.SemiBold)
                IconButton(onClick = { vm.delete(log) }) { Icon(Icons.Filled.Delete, contentDescription = tr(TS.delete)) }
            }
        }
    }
}

@Composable
private fun Stepper(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        OutlinedButton(onClick = onMinus) { Text("−") }
        Text(value, modifier = Modifier.padding(horizontal = 10.dp), fontWeight = FontWeight.Bold)
        OutlinedButton(onClick = onPlus) { Text("+") }
    }
}
