package com.tamilnaatkaatti.pro.ui.astro

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tamilnaatkaatti.pro.data.prefs.AppLanguage
import com.tamilnaatkaatti.pro.data.prefs.AppSettings
import com.tamilnaatkaatti.pro.data.repo.CalendarRange
import com.tamilnaatkaatti.pro.engine.astrology.DailyPalan
import com.tamilnaatkaatti.pro.engine.astrology.GrahaPosition
import com.tamilnaatkaatti.pro.engine.astrology.MonthlyPalan
import com.tamilnaatkaatti.pro.engine.astrology.SaniPhase
import com.tamilnaatkaatti.pro.engine.astrology.WeeklyPalan
import com.tamilnaatkaatti.pro.engine.astrology.YearlyPalan
import com.tamilnaatkaatti.pro.engine.panchangam.Label
import com.tamilnaatkaatti.pro.engine.panchangam.Rasi
import com.tamilnaatkaatti.pro.engine.panchangam.TamilWeekday
import com.tamilnaatkaatti.pro.ui.common.Fmt
import com.tamilnaatkaatti.pro.ui.common.InfoCard
import com.tamilnaatkaatti.pro.ui.common.InfoRow
import com.tamilnaatkaatti.pro.ui.i18n.LocalLanguage
import com.tamilnaatkaatti.pro.ui.i18n.S
import com.tamilnaatkaatti.pro.ui.i18n.text
import com.tamilnaatkaatti.pro.ui.i18n.tr
import com.tamilnaatkaatti.pro.ui.theme.LocalSheetPalette
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun RasipalanScreen(
    viewModel: AstroViewModel,
    settings: AppSettings,
    date: LocalDate,
    onPickRasi: (Rasi) -> Unit,
    onBack: () -> Unit,
) {
    val rasi = settings.myRasi ?: Rasi.MESHAM
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf(S.tabDaily, S.tabWeekly, S.tabMonthly, S.tabYearly)

    AstroScaffold(tr(S.rasipalan), onBack) {
        item {
            Text(tr(if (settings.myRasi == null) S.pickRasi else S.myRasi), style = MaterialTheme.typography.labelLarge)
            RasiPicker(rasi, onPickRasi)
        }
        item {
            TabRow(selectedTabIndex = tab) {
                tabs.forEachIndexed { i, label ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text(tr(label), maxLines = 1) })
                }
            }
        }
        item {
            when (tab) {
                0 -> DailyTab(viewModel, rasi, date, settings.locationId)
                1 -> WeeklyTab(viewModel, rasi, date, settings.locationId)
                2 -> MonthlyTab(viewModel, rasi, YearMonth.from(date), settings.locationId)
                else -> YearlyTab(viewModel, rasi, date.year, settings.locationId)
            }
        }
        item { Text(tr(S.gocharaNote), style = MaterialTheme.typography.bodySmall, color = LocalSheetPalette.current.mutedInk) }
    }
}

@Composable
private fun DailyTab(viewModel: AstroViewModel, rasi: Rasi, date: LocalDate, locationId: String) {
    val lang = LocalLanguage.current
    val result by produceState<Result<DailyPalan>?>(null, rasi, date, locationId) { value = viewModel.daily(rasi, date, locationId) }
    val r = result ?: return Loading()
    val palan = r.getOrElse { return ErrorText(it.message ?: "") }
    InfoCard("${tr(rasi)} · ${Fmt.longDate(date, lang)}") {
        if (palan.isChandrashtamam) {
            Text(tr(S.chandrashtamamWarning), color = LocalSheetPalette.current.bad, fontWeight = FontWeight.Bold)
        }
        palan.moon.forEachIndexed { i, pos ->
            PositionRow(pos, showFrom = i > 0, day = date)
        }
    }
}

@Composable
private fun PositionRow(pos: GrahaPosition, showFrom: Boolean, day: LocalDate) {
    val lang = LocalLanguage.current
    val head = buildString {
        append(pos.graha.text(lang)).append(": ").append(pos.rasi.text(lang))
        append(" (").append(houseLabel(pos.house, lang == AppLanguage.TAMIL)).append(")")
        if (showFrom) append(" · ").append(S.fromTime.text(lang)).append(" ").append(Fmt.timeOn(pos.from, day, lang))
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        ScoreDot(pos.text.score)
        Spacer(Modifier.width(8.dp))
        Text(head, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
    }
    Text(tr(pos.text), style = MaterialTheme.typography.bodyLarge, color = scoreColor(pos.text.score))
}

@Composable
private fun WeeklyTab(viewModel: AstroViewModel, rasi: Rasi, date: LocalDate, locationId: String) {
    val lang = LocalLanguage.current
    val result by produceState<Result<WeeklyPalan>?>(null, rasi, date, locationId) { value = viewModel.weekly(rasi, date, locationId) }
    val r = result ?: return Loading()
    val w = r.getOrElse { return ErrorText(it.message ?: "") }
    InfoCard("${tr(rasi)} · ${Fmt.shortDate(w.start, lang)} – ${Fmt.shortDate(w.start.plusDays(6), lang)}") {
        Text(tr(w.summary), fontWeight = FontWeight.SemiBold, color = scoreColor(w.summary.score))
        w.days.forEach { d ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                ScoreDot(d.score)
                Spacer(Modifier.width(8.dp))
                val note = if (d.chandrashtamam) " · ${tr(S.chandrashtamam)}" else ""
                Text("${TamilWeekday.of(d.date).text(lang)} ${Fmt.shortDate(d.date, lang)} · ${S.moonIn.text(lang)} ${houseLabel(d.house, lang == AppLanguage.TAMIL)}$note", style = MaterialTheme.typography.bodyMedium)
            }
        }
        InfoRow(tr(S.goodDays), w.goodDays.joinToString(", ") { Fmt.shortDate(it, lang) }.ifEmpty { "—" }, LocalSheetPalette.current.good)
        InfoRow(tr(S.cautionDays), w.cautionDays.joinToString(", ") { Fmt.shortDate(it, lang) }.ifEmpty { "—" }, LocalSheetPalette.current.bad)
    }
}

@Composable
private fun MonthlyTab(viewModel: AstroViewModel, rasi: Rasi, month: YearMonth, locationId: String) {
    val lang = LocalLanguage.current
    val result by produceState<Result<MonthlyPalan>?>(null, rasi, month, locationId) { value = viewModel.monthly(rasi, month, locationId) }
    val r = result ?: return Loading()
    val m = r.getOrElse { return ErrorText(it.message ?: "") }
    InfoCard("${tr(rasi)} · ${Fmt.monthYear(month, lang)}") {
        Text(tr(m.summary), fontWeight = FontWeight.SemiBold, color = scoreColor(m.summary.score))
        Text(tr(S.sunTransit), style = MaterialTheme.typography.labelLarge)
        m.sun.forEachIndexed { i, pos -> PositionRow(pos, showFrom = i > 0, day = month.atDay(1)) }
        InfoRow(tr(S.goodDays), "${m.goodDayCount} / ${m.days.size}", LocalSheetPalette.current.good)
        InfoRow(tr(S.chandrashtamamDays), m.chandrashtamamDays.joinToString(", ") { Fmt.shortDate(it, lang) }.ifEmpty { "—" }, LocalSheetPalette.current.bad)
    }
}

@Composable
private fun YearlyTab(viewModel: AstroViewModel, rasi: Rasi, initialYear: Int, locationId: String) {
    var year by rememberSaveable { mutableIntStateOf(initialYear.coerceIn(CalendarRange.FIRST.year, CalendarRange.LAST.year)) }
    val lang = LocalLanguage.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        (CalendarRange.FIRST.year..CalendarRange.LAST.year).forEach { y ->
            FilterChip(selected = y == year, onClick = { year = y }, label = { Text(y.toString()) })
        }
    }
    val result by produceState<Result<YearlyPalan>?>(null, rasi, year, locationId) { value = viewModel.yearly(rasi, year, locationId) }
    val r = result ?: return Loading()
    val y = r.getOrElse { return ErrorText(it.message ?: "") }
    InfoCard("${tr(rasi)} · $year") {
        Text(tr(y.summary), fontWeight = FontWeight.SemiBold, color = scoreColor(y.summary.score))
        val phases = y.saniPhases.filter { it != SaniPhase.NONE }
        if (phases.isNotEmpty()) InfoRow(tr(S.saniPhase), phases.joinToString(", ") { it.text(lang) }, LocalSheetPalette.current.bad, emphasize = true)
        TransitSection(S.jupiterTransit, y.jupiter)
        TransitSection(S.saturnTransit, y.saturn)
        TransitSection(S.rahuTransit, y.rahu)
        TransitSection(S.ketuTransit, y.ketu)
    }
}

@Composable
private fun TransitSection(title: Label, list: List<GrahaPosition>) {
    val lang = LocalLanguage.current
    Text(tr(title), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    list.forEach { pos ->
        Text(
            "${Fmt.shortDate(pos.from.toLocalDate(), lang)} – ${Fmt.shortDate(pos.to.toLocalDate(), lang)}",
            style = MaterialTheme.typography.labelMedium,
            color = LocalSheetPalette.current.mutedInk,
        )
        PositionRow(pos, showFrom = false, day = pos.from.toLocalDate())
    }
}
