package com.tamilnaatkaatti.pro.ui.daily

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tamilnaatkaatti.pro.data.prefs.AppSettings
import com.tamilnaatkaatti.pro.data.repo.CalendarRange
import com.tamilnaatkaatti.pro.ui.DayData
import com.tamilnaatkaatti.pro.ui.MainViewModel
import com.tamilnaatkaatti.pro.ui.common.Fmt
import com.tamilnaatkaatti.pro.ui.i18n.LocalLanguage
import com.tamilnaatkaatti.pro.ui.i18n.S
import com.tamilnaatkaatti.pro.ui.i18n.tr
import com.tamilnaatkaatti.pro.share.ShareHelper
import com.tamilnaatkaatti.pro.ui.theme.LocalSheetPalette
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyScreen(viewModel: MainViewModel, settings: AppSettings, onOpenNotes: (LocalDate) -> Unit) {
    val lang = LocalLanguage.current
    val selected by viewModel.selectedDate.collectAsStateWithLifecycle()
    val holidayInfo by viewModel.holidayInfo.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(initialPage = CalendarRange.dayIndex(selected)) { CalendarRange.dayCount }
    var showPicker by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalSheetPalette.current

    // Outside change (Today button, date picker, month grid tap) moves the pager.
    LaunchedEffect(selected) {
        val target = CalendarRange.dayIndex(selected)
        if (pagerState.currentPage != target) {
            if (abs(pagerState.currentPage - target) <= 3) pagerState.animateScrollToPage(target)
            else pagerState.scrollToPage(target)
        }
    }
    // A swipe that settles on a new page becomes the selected date.
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { viewModel.selectDate(CalendarRange.dateAt(it)) }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(tr(S.appName), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(Fmt.longDate(selected, lang), style = MaterialTheme.typography.labelMedium)
                    }
                },
                navigationIcon = {
                    TextButton(onClick = { viewModel.goToToday() }) {
                        Text(tr(S.today), color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    IconButton(onClick = {
                        scope.launch {
                            val data = viewModel.dayForShare(selected) ?: return@launch
                            ShareHelper.shareDailySheet(context, data.panchangam, data.events, lang, palette)
                        }
                    }) {
                        Icon(Icons.Filled.Share, contentDescription = tr(S.shareSheet))
                    }
                    IconButton(onClick = { showPicker = true }) {
                        Icon(Icons.Filled.DateRange, contentDescription = tr(S.pickDate))
                    }
                },
            )
        },
    ) { padding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.padding(padding).fillMaxSize(),
            key = { it },
        ) { page ->
            DayPage(viewModel, settings, CalendarRange.dateAt(page), holidayInfo.error, onOpenNotes)
        }
    }

    if (showPicker) {
        DatePickerFor(
            initial = selected,
            onPick = { viewModel.selectDate(it) },
            onDismiss = { showPicker = false },
        )
    }
}

@Composable
private fun DayPage(viewModel: MainViewModel, settings: AppSettings, date: LocalDate, holidayError: String?, onOpenNotes: (LocalDate) -> Unit) {
    val notes by remember(date) { viewModel.notesFor(date) }.collectAsState(emptyList())
    val data by produceState<DayData?>(initialValue = null, date, settings.locationId, settings.kalamMode) {
        value = viewModel.loadDay(date, settings.locationId, settings.kalamMode)
    }
    val loaded = data
    if (loaded == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else {
        DailySheet(loaded, holidayError, notes) { onOpenNotes(date) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
private object CalendarRangeSelectable : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long): Boolean {
        val d = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
        return !d.isBefore(CalendarRange.FIRST) && !d.isAfter(CalendarRange.LAST)
    }

    override fun isSelectableYear(year: Int): Boolean = year in CalendarRange.FIRST.year..CalendarRange.LAST.year
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerFor(initial: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        yearRange = CalendarRange.FIRST.year..CalendarRange.LAST.year,
        selectableDates = CalendarRangeSelectable,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                onDismiss()
            }) { Text(tr(S.ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr(S.cancel)) }
        },
    ) {
        DatePicker(state = state)
    }
}
