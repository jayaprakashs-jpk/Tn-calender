package com.tamilnaatkaatti.pro.ui.monthly

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.PaddingValues
import com.tamilnaatkaatti.pro.data.prefs.AppSettings
import com.tamilnaatkaatti.pro.data.repo.CalendarRange
import com.tamilnaatkaatti.pro.engine.calendar.CalendarEvent
import com.tamilnaatkaatti.pro.engine.calendar.EventKind
import com.tamilnaatkaatti.pro.engine.panchangam.DaySummary
import com.tamilnaatkaatti.pro.engine.panchangam.Label
import com.tamilnaatkaatti.pro.engine.panchangam.TamilWeekday
import com.tamilnaatkaatti.pro.ui.MainViewModel
import com.tamilnaatkaatti.pro.ui.MonthData
import com.tamilnaatkaatti.pro.ui.common.Fmt
import com.tamilnaatkaatti.pro.ui.i18n.LocalLanguage
import com.tamilnaatkaatti.pro.ui.i18n.S
import com.tamilnaatkaatti.pro.ui.i18n.text
import com.tamilnaatkaatti.pro.ui.i18n.tr
import com.tamilnaatkaatti.pro.ui.theme.LocalSheetPalette
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthlyScreen(viewModel: MainViewModel, settings: AppSettings, onOpenDay: (LocalDate) -> Unit) {
    val lang = LocalLanguage.current
    val selected by viewModel.selectedDate.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(initialPage = CalendarRange.monthIndex(selected)) { CalendarRange.monthCount }
    val scope = rememberCoroutineScope()
    val shownMonth = CalendarRange.monthAt(pagerState.currentPage)
    val today = viewModel.today()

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
                title = { Text(Fmt.monthYear(shownMonth, lang), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        enabled = pagerState.currentPage > 0,
                        onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                    ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = tr(S.previousMonth)) }
                },
                actions = {
                    TextButton(onClick = {
                        viewModel.goToToday()
                        scope.launch { pagerState.scrollToPage(CalendarRange.monthIndex(today)) }
                    }) { Text(tr(S.today), color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold) }
                    IconButton(
                        enabled = pagerState.currentPage < CalendarRange.monthCount - 1,
                        onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                    ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = tr(S.nextMonth)) }
                },
            )
        },
    ) { padding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.padding(padding).fillMaxSize(),
            key = { it },
        ) { page ->
            MonthPage(viewModel, settings, CalendarRange.monthAt(page), today, onOpenDay)
        }
    }
}

@Composable
private fun MonthPage(viewModel: MainViewModel, settings: AppSettings, month: YearMonth, today: LocalDate, onOpenDay: (LocalDate) -> Unit) {
    val data by produceState<MonthData?>(initialValue = null, month, settings.locationId) {
        value = viewModel.loadMonth(month, settings.locationId)
    }
    val loaded = data
    if (loaded == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val noteDays by remember(month) { viewModel.noteDays(month) }.collectAsState(emptySet())
    val datesWithEvents = loaded.eventsByDate.keys.sorted()
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { TamilMonthsLine(loaded) }
        item { WeekdayHeader() }
        item { MonthGrid(loaded, noteDays, today, onOpenDay) }
        item {
            Text(
                tr(S.festivals),
                style = MaterialTheme.typography.titleMedium,
                color = LocalSheetPalette.current.header,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        if (datesWithEvents.isEmpty()) {
            item { Text(tr(S.noEvents), color = LocalSheetPalette.current.mutedInk) }
        } else {
            items(datesWithEvents, key = { it.toString() }) { date ->
                EventDayRow(date, loaded.eventsByDate[date].orEmpty(), onOpenDay)
            }
        }
    }
}

@Composable
private fun TamilMonthsLine(data: MonthData) {
    val pal = LocalSheetPalette.current
    val lang = LocalLanguage.current
    val months = data.days.map { it.tamilDate.month }.distinct().joinToString(" – ") { it.text(lang) }
    val years = data.days.map { it.tamilDate.yearName }.distinct().joinToString(" / ") { it.text(lang) }
    Text(
        "$months · $years ${tr(S.year)}",
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
        color = pal.header,
        fontWeight = FontWeight.SemiBold,
    )
}

private val WEEKDAY_SHORT = listOf(
    Label("ஞா", "Sun"), Label("தி", "Mon"), Label("செ", "Tue"), Label("பு", "Wed"),
    Label("வி", "Thu"), Label("வெ", "Fri"), Label("ச", "Sat"),
)

@Composable
private fun WeekdayHeader() {
    val pal = LocalSheetPalette.current
    Row(Modifier.fillMaxWidth()) {
        TamilWeekday.entries.forEach { wd ->
            Text(
                tr(WEEKDAY_SHORT[wd.ordinal]),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (wd == TamilWeekday.SUNDAY) pal.holiday else pal.mutedInk,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MonthGrid(data: MonthData, noteDays: Set<LocalDate>, today: LocalDate, onOpenDay: (LocalDate) -> Unit) {
    val lead = data.month.atDay(1).dayOfWeek.value % 7
    val total = lead + data.days.size
    val weeks = (total + 6) / 7
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (w in 0 until weeks) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (c in 0 until 7) {
                    val index = w * 7 + c - lead
                    Box(Modifier.weight(1f).aspectRatio(0.78f)) {
                        if (index in data.days.indices) {
                            val day = data.days[index]
                            DayCell(day, data.eventsByDate[day.date].orEmpty(), day.date in noteDays, day.date == today) { onOpenDay(day.date) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(day: DaySummary, events: List<CalendarEvent>, hasNote: Boolean, isToday: Boolean, onClick: () -> Unit) {
    val pal = LocalSheetPalette.current
    val holiday = events.any { it.holiday }
    val red = holiday || day.weekday == TamilWeekday.SUNDAY
    val bg = when {
        holiday -> pal.holiday.copy(alpha = 0.12f)
        else -> pal.paper
    }
    Column(
        Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(
                BorderStroke(if (isToday) 2.dp else 1.dp, if (isToday) MaterialTheme.colorScheme.primary else pal.border.copy(alpha = 0.5f)),
                RoundedCornerShape(8.dp),
            )
            .clickable(onClick = onClick)
            .padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Text(
            day.date.dayOfMonth.toString(),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = if (red) pal.holiday else pal.ink,
        )
        Text(
            if (day.tamilDate.day == 1) tr(day.tamilDate.month) else day.tamilDate.day.toString(),
            fontSize = 11.sp,
            color = pal.header,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            when (day.tithi.number) {
                30 -> Dot(Color(0xFF212121), null)
                15 -> Dot(Color(0xFFFFF3C4), pal.accent)
            }
            if (events.any { it.kind == EventKind.FESTIVAL || it.kind == EventKind.GOVT_HOLIDAY }) Dot(pal.holiday, null)
            if (events.any { it.kind == EventKind.MUHURTHAM }) Dot(pal.good, null)
            if (events.any { it.kind == EventKind.VIRATHAM }) Dot(pal.accent, null)
            if (hasNote) Dot(pal.header, null)
        }
    }
}

@Composable
private fun Dot(fill: Color, ring: Color?) {
    val base = Modifier.size(7.dp).clip(CircleShape).background(fill)
    Box(if (ring != null) base.border(1.dp, ring, CircleShape) else base)
}

@Composable
private fun EventDayRow(date: LocalDate, events: List<CalendarEvent>, onOpenDay: (LocalDate) -> Unit) {
    val pal = LocalSheetPalette.current
    val lang = LocalLanguage.current
    val holiday = events.any { it.holiday }
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onOpenDay(date) },
        shape = RoundedCornerShape(10.dp),
        color = if (holiday) pal.holiday.copy(alpha = 0.10f) else pal.paper,
        border = BorderStroke(1.dp, pal.border.copy(alpha = 0.6f)),
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.width(64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(date.dayOfMonth.toString(), fontWeight = FontWeight.Bold, fontSize = 20.sp, color = if (holiday) pal.holiday else pal.ink)
                Text(TamilWeekday.of(date).text(lang), style = MaterialTheme.typography.labelSmall, color = pal.mutedInk, maxLines = 1)
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                events.forEach { e ->
                    val suffix = when {
                        e.holiday -> " · ${tr(S.governmentHoliday)}"
                        else -> ""
                    } + if (e.tentative) " (${tr(S.tentative)})" else ""
                    Text(
                        tr(e) + suffix,
                        color = if (e.holiday) pal.holiday else pal.ink,
                        fontWeight = if (e.holiday || e.kind == EventKind.FESTIVAL) FontWeight.SemiBold else FontWeight.Normal,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Spacer(Modifier.height(2.dp))
            }
        }
    }
}
