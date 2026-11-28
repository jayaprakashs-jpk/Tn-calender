package com.tamilnaatkaatti.pro.ui.daily

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamilnaatkaatti.pro.data.prefs.AppLanguage
import com.tamilnaatkaatti.pro.data.db.NoteEntity
import com.tamilnaatkaatti.pro.engine.calendar.CalendarEvent
import com.tamilnaatkaatti.pro.engine.panchangam.Bilingual
import com.tamilnaatkaatti.pro.engine.panchangam.DayPanchangam
import com.tamilnaatkaatti.pro.engine.panchangam.GowriSlot
import com.tamilnaatkaatti.pro.engine.panchangam.KalamMode
import com.tamilnaatkaatti.pro.engine.panchangam.TamilWeekday
import com.tamilnaatkaatti.pro.engine.panchangam.Timed
import com.tamilnaatkaatti.pro.ui.DayData
import com.tamilnaatkaatti.pro.ui.common.Fmt
import com.tamilnaatkaatti.pro.ui.common.InfoCard
import com.tamilnaatkaatti.pro.ui.common.InfoRow
import com.tamilnaatkaatti.pro.ui.i18n.LocalLanguage
import com.tamilnaatkaatti.pro.ui.i18n.S
import com.tamilnaatkaatti.pro.ui.i18n.TS
import com.tamilnaatkaatti.pro.ui.i18n.text
import com.tamilnaatkaatti.pro.ui.i18n.tr
import com.tamilnaatkaatti.pro.ui.theme.LocalSheetPalette
import com.tamilnaatkaatti.pro.ui.theme.bigDateStyle
import java.time.LocalDate

@Composable
fun DailySheet(data: DayData, holidayError: String?, notes: List<NoteEntity>, onOpenNotes: () -> Unit) {
    val p = data.panchangam
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SheetHeader(p, data.events)
        NotesCard(notes, onOpenNotes)
        TimesCard(p)
        DayQualityCard(p)
        PanchangamCard(p)
        SunMoonCard(p)
        GowriCard(p)
        Footer(p, holidayError)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SheetHeader(p: DayPanchangam, events: List<CalendarEvent>) {
    val pal = LocalSheetPalette.current
    val lang = LocalLanguage.current
    val redDay = p.weekday == TamilWeekday.SUNDAY || events.any { it.holiday }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = pal.paper),
        border = BorderStroke(2.dp, pal.accent),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(pal.header)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${tr(p.tamilDate.yearName)} ${tr(S.year)}",
                    color = pal.onHeader, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    tr(p.weekday),
                    color = pal.accent, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall,
                )
            }
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "${tr(p.tamilDate.month)} ${p.tamilDate.day}",
                    color = pal.header, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    p.date.dayOfMonth.toString(),
                    style = bigDateStyle,
                    color = if (redDay) pal.holiday else pal.ink,
                )
                Text(
                    Fmt.monthName(p.date.monthValue, lang) + " " + p.date.year,
                    color = pal.ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "${tr(p.paksha)} · ${tr(p.tithiAtSunrise)} · ${tr(p.nakshatraAtSunrise)}",
                    color = pal.mutedInk, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                )
                if (events.isNotEmpty()) {
                    FlowRow(
                        Modifier.fillMaxWidth().padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        events.forEach { EventChip(it) }
                    }
                }
            }
        }
    }
}

@Composable
private fun EventChip(event: CalendarEvent) {
    val pal = LocalSheetPalette.current
    val bg = if (event.holiday) pal.holiday else pal.accent.copy(alpha = 0.22f)
    val fg = if (event.holiday) Color.White else pal.ink
    val suffix = if (event.tentative) " (${tr(S.tentative)})" else ""
    Surface(shape = RoundedCornerShape(10.dp), color = bg) {
        Text(
            tr(event) + suffix,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun NotesCard(notes: List<NoteEntity>, onOpenNotes: () -> Unit) {
    val pal = LocalSheetPalette.current
    InfoCard(tr(TS.notesForDay)) {
        notes.take(5).forEach { n ->
            Text(
                (if (n.isTodo) (if (n.isDone) "☑ " else "☐ ") else "• ") + n.title,
                color = if (n.isDone) pal.mutedInk else pal.ink,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (notes.size > 5) Text("+${notes.size - 5}", color = pal.mutedInk)
        TextButton(onClick = onOpenNotes) { Text(if (notes.isEmpty()) tr(TS.newNote) else tr(TS.openNotes)) }
    }
}

@Composable
private fun TimesCard(p: DayPanchangam) {
    val pal = LocalSheetPalette.current
    val lang = LocalLanguage.current
    InfoCard(tr(S.nallaNeram)) {
        InfoRow(tr(S.morning), Fmt.spans(p.nallaNeramMorning, lang), pal.good, emphasize = true)
        InfoRow(tr(S.evening), Fmt.spans(p.nallaNeramEvening, lang), pal.good, emphasize = true)
        InfoRow(tr(S.rahuKalam), Fmt.span(p.rahuKalam, lang), pal.bad, emphasize = true)
        InfoRow(tr(S.yamagandam), Fmt.span(p.yamagandam, lang), pal.bad, emphasize = true)
        InfoRow(tr(S.kuligai), Fmt.span(p.kuligai, lang))
        InfoRow(
            tr(S.gowriNallaNeram),
            p.gowriNallaNeram.joinToString("\n") { "${it.type.text(lang)}  ${Fmt.span(it.span, lang)}" },
        )
    }
}

@Composable
private fun DayQualityCard(p: DayPanchangam) {
    val lang = LocalLanguage.current
    InfoCard("${tr(S.soolam)} · ${tr(S.nokkuNaal)} · ${tr(S.chandrashtamam)}") {
        InfoRow(tr(S.soolam), tr(p.soolam.direction), emphasize = true)
        InfoRow(tr(S.parigaram), tr(p.soolam.parigaram))
        InfoRow(tr(S.nokkuNaal), tr(p.nokkuNaal))
        InfoRow(
            tr(S.chandrashtamam),
            p.chandrashtamam.joinToString("\n") { c ->
                val stars = c.natalNakshatras.joinToString(", ") { it.text(lang) }
                "${c.natalRasi.text(lang)} ($stars) – ${Fmt.timeOn(c.span.end, p.date, lang)} ${S.upTo.text(lang)}"
            },
        )
    }
}

private fun <T : Bilingual> timedLines(list: List<Timed<T>>, day: LocalDate, lang: AppLanguage): String =
    list.joinToString("\n") { "${it.value.text(lang)} – ${Fmt.timeOn(it.end, day, lang)} ${S.upTo.text(lang)}" }

@Composable
private fun PanchangamCard(p: DayPanchangam) {
    val lang = LocalLanguage.current
    val lunar = p.lunarMonth.let { (if (it.adhika) S.adhika.text(lang) + " " else "") + it.name.text(lang) }
    InfoCard(tr(S.panchangam)) {
        InfoRow(tr(S.thithi), timedLines(p.tithis, p.date, lang), emphasize = true)
        InfoRow(tr(S.natchathiram), timedLines(p.nakshatras, p.date, lang), emphasize = true)
        InfoRow(tr(S.yogam), timedLines(p.yogams, p.date, lang))
        InfoRow(tr(S.karanam), timedLines(p.karanams, p.date, lang))
        InfoRow(tr(S.paksha), tr(p.paksha))
        InfoRow(tr(S.lunarMonth), lunar)
        InfoRow(tr(S.sunRasi), tr(p.sunRasi))
        InfoRow(tr(S.moonRasi), timedLines(p.moonRasis, p.date, lang))
    }
}

@Composable
private fun SunMoonCard(p: DayPanchangam) {
    val lang = LocalLanguage.current
    InfoCard("${tr(S.sunrise)} · ${tr(S.sunset)}") {
        InfoRow(tr(S.sunrise), Fmt.time(p.sunrise, lang), emphasize = true)
        InfoRow(tr(S.sunset), Fmt.time(p.sunset, lang), emphasize = true)
        InfoRow(tr(S.moonrise), p.moonrise?.let { Fmt.time(it, lang) } ?: tr(S.noMoonrise))
        p.sankranti?.let { InfoRow(tr(S.sankranti), Fmt.longDate(it.toLocalDate(), lang) + "  " + Fmt.time(it, lang)) }
        InfoRow(tr(S.ayanamsa), Fmt.degrees(p.ayanamsaDeg))
    }
}

@Composable
private fun GowriCard(p: DayPanchangam) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    InfoCard(tr(S.gowriPanchangam)) {
        if (expanded) {
            GowriTable(tr(S.day), p.gowriDay)
            GowriTable(tr(S.night), p.gowriNight)
        }
        TextButton(onClick = { expanded = !expanded }) {
            Text(if (expanded) tr(S.hideGowri) else tr(S.showGowri))
        }
    }
}

@Composable
private fun GowriTable(title: String, slots: List<GowriSlot>) {
    val pal = LocalSheetPalette.current
    val lang = LocalLanguage.current
    Text(title, style = MaterialTheme.typography.labelLarge, color = pal.mutedInk, fontWeight = FontWeight.Bold)
    slots.forEach { slot ->
        InfoRow(
            Fmt.span(slot.span, lang),
            slot.type.text(lang),
            valueColor = if (slot.type.isGood) pal.good else pal.bad,
            emphasize = true,
        )
    }
}

@Composable
private fun Footer(p: DayPanchangam, holidayError: String?) {
    val pal = LocalSheetPalette.current
    val mode = if (p.kalamMode == KalamMode.TRADITIONAL) tr(S.kalamTraditional) else tr(S.kalamSunrise)
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("${tr(p.location)} · $mode", color = pal.mutedInk, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        if (holidayError != null) {
            Text("${tr(S.holidayFileError)}: $holidayError", color = pal.bad, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }
}
