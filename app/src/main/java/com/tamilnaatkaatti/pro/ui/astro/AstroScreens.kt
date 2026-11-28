package com.tamilnaatkaatti.pro.ui.astro

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tamilnaatkaatti.pro.data.prefs.AppLanguage
import com.tamilnaatkaatti.pro.data.prefs.AppSettings
import com.tamilnaatkaatti.pro.engine.astrology.AstroGuide
import com.tamilnaatkaatti.pro.engine.astrology.Grade
import com.tamilnaatkaatti.pro.engine.astrology.PoruthamCalculator
import com.tamilnaatkaatti.pro.engine.astrology.PoruthamReport
import com.tamilnaatkaatti.pro.engine.panchangam.Bilingual
import com.tamilnaatkaatti.pro.engine.panchangam.Nakshatra
import com.tamilnaatkaatti.pro.engine.panchangam.Rasi
import com.tamilnaatkaatti.pro.ui.common.Fmt
import com.tamilnaatkaatti.pro.ui.common.InfoCard
import com.tamilnaatkaatti.pro.ui.common.InfoRow
import com.tamilnaatkaatti.pro.ui.i18n.LocalLanguage
import com.tamilnaatkaatti.pro.ui.i18n.S
import com.tamilnaatkaatti.pro.ui.i18n.text
import com.tamilnaatkaatti.pro.ui.i18n.tr
import com.tamilnaatkaatti.pro.ui.theme.LocalSheetPalette

object AstroRoutes {
    const val HUB = "astro"
    const val RASIPALAN = "astro/rasipalan"
    const val GURU = "astro/guru"
    const val PORUTHAM = "astro/porutham"
    const val GUIDE = "astro/guide"
}

@Composable
fun AstroHubScreen(onOpen: (String) -> Unit) {
    AstroScaffold(tr(S.astrology), onBack = null) {
        item { HubCard(tr(S.rasipalan), tr(S.rasipalanSub)) { onOpen(AstroRoutes.RASIPALAN) } }
        item { HubCard(tr(S.guruPeyarchi), tr(S.guruPeyarchiSub)) { onOpen(AstroRoutes.GURU) } }
        item { HubCard(tr(S.porutham), tr(S.poruthamSub)) { onOpen(AstroRoutes.PORUTHAM) } }
        item { HubCard(tr(S.guide), tr(S.guideSub)) { onOpen(AstroRoutes.GUIDE) } }
    }
}

@Composable
fun GuruPeyarchiScreen(viewModel: AstroViewModel, settings: AppSettings, onBack: () -> Unit) {
    val lang = LocalLanguage.current
    val pal = LocalSheetPalette.current
    val result by produceState<Result<List<GuruPeyarchiItem>>?>(null, settings.locationId) {
        value = viewModel.guruPeyarchi(settings.locationId)
    }
    AstroScaffold(tr(S.guruPeyarchi), onBack) {
        val r = result
        when {
            r == null -> item { Loading() }
            r.isFailure -> item { ErrorText(r.exceptionOrNull()?.message ?: "") }
            else -> items(r.getOrThrow(), key = { it.ingress.jd }) { item ->
                val retro = if (item.ingress.retrograde) " (${tr(S.vakra)})" else ""
                InfoCard("${tr(item.ingress.from)} → ${tr(item.ingress.to)}$retro") {
                    Text(Fmt.longDate(item.time.toLocalDate(), lang) + "  " + Fmt.time(item.time, lang), fontWeight = FontWeight.SemiBold)
                    val mine = settings.myRasi
                    val ordered = if (mine == null) item.results else item.results.sortedBy { if (it.first == mine) 0 else 1 }
                    ordered.forEach { (rasi, text) ->
                        Row(verticalAlignment = Alignment.Top) {
                            Column(Modifier.padding(top = 6.dp)) { ScoreDot(text.score) }
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    "${tr(rasi)} · ${houseLabel(text.house, lang == AppLanguage.TAMIL)}",
                                    fontWeight = if (rasi == mine) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (rasi == mine) pal.header else pal.ink,
                                )
                                Text(tr(text), style = MaterialTheme.typography.bodyMedium, color = scoreColor(text.score))
                            }
                        }
                    }
                }
            }
        }
        item { Text(tr(S.gocharaNote), style = MaterialTheme.typography.bodySmall, color = pal.mutedInk) }
    }
}

/** A plain button that opens a list. Avoids the still-changing ExposedDropdownMenu API. */
@Composable
private fun <T : Bilingual> Picker(label: String, value: T, options: List<T>, onPick: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = LocalSheetPalette.current.mutedInk)
        Box {
            OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) { Text(tr(value)) }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }, modifier = Modifier.heightIn(max = 380.dp)) {
                options.forEach { option ->
                    DropdownMenuItem(text = { Text(tr(option)) }, onClick = { onPick(option); open = false })
                }
            }
        }
    }
}

@Composable
fun PoruthamScreen(viewModel: AstroViewModel, onBack: () -> Unit) {
    var girlStar by rememberSaveable { mutableStateOf(Nakshatra.ASWINI) }
    var girlRasi by rememberSaveable { mutableStateOf(Rasi.MESHAM) }
    var boyStar by rememberSaveable { mutableStateOf(Nakshatra.ROHINI) }
    var boyRasi by rememberSaveable { mutableStateOf(Rasi.RISHABAM) }
    var report by remember { mutableStateOf<PoruthamReport?>(null) }

    AstroScaffold(tr(S.porutham), onBack) {
        item {
            InfoCard(tr(S.girl)) {
                Picker(tr(S.star), girlStar, Nakshatra.entries) {
                    girlStar = it
                    girlRasi = PoruthamCalculator.rasisOf(it).first()
                    report = null
                }
                Picker(tr(S.rasi), girlRasi, PoruthamCalculator.rasisOf(girlStar)) { girlRasi = it; report = null }
            }
        }
        item {
            InfoCard(tr(S.boy)) {
                Picker(tr(S.star), boyStar, Nakshatra.entries) {
                    boyStar = it
                    boyRasi = PoruthamCalculator.rasisOf(it).first()
                    report = null
                }
                Picker(tr(S.rasi), boyRasi, PoruthamCalculator.rasisOf(boyStar)) { boyRasi = it; report = null }
            }
        }
        item {
            Button(onClick = { report = viewModel.porutham(girlStar, girlRasi, boyStar, boyRasi) }, modifier = Modifier.fillMaxWidth()) {
                Text(tr(S.check))
            }
        }
        report?.let { rep ->
            item {
                val pal = LocalSheetPalette.current
                InfoCard("${tr(S.scoreOutOf)}: ${"%.1f".format(rep.score)}") {
                    Text(tr(rep.verdict), fontWeight = FontWeight.Bold, color = if (rep.essentialFailed.isEmpty()) pal.good else pal.bad)
                    rep.results.forEach { res ->
                        val color = when (res.grade) {
                            Grade.UTHAMAM -> pal.good
                            Grade.MADHYAMAM -> pal.accent
                            Grade.ILLAI -> pal.bad
                        }
                        InfoRow(tr(res.type), "${tr(res.grade)}\n${tr(res.reason)}", color, emphasize = res.type.essential)
                    }
                }
            }
        }
        item { Text(tr(S.poruthamNote), style = MaterialTheme.typography.bodySmall, color = LocalSheetPalette.current.mutedInk) }
    }
}

@Composable
fun AstroGuideScreen(viewModel: AstroViewModel, onBack: () -> Unit) {
    val lang = LocalLanguage.current
    val result by produceState<Result<AstroGuide>?>(null) { value = viewModel.guide() }
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }

    AstroScaffold(tr(S.guide), onBack) {
        val r = result
        if (r == null) {
            item { Loading() }
            return@AstroScaffold
        }
        val guide = r.getOrElse {
            item { ErrorText(it.message ?: "") }
            return@AstroScaffold
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(tr(S.search)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = category == null, onClick = { category = null }, label = { Text(tr(S.all)) })
                guide.categories.forEach { c ->
                    FilterChip(
                        selected = category == c.id,
                        onClick = { category = c.id },
                        label = { Text(if (lang == AppLanguage.TAMIL) c.ta else c.en) },
                    )
                }
            }
        }
        val hits = guide.search(query, category)
        if (hits.isEmpty()) {
            item { Text(tr(S.noResults)) }
        } else {
            items(hits, key = { it.id }) { e ->
                val q = if (lang == AppLanguage.TAMIL) e.qTa else e.qEn
                val a = if (lang == AppLanguage.TAMIL) e.aTa else e.aEn
                InfoCard(q, Modifier.clickable { openId = if (openId == e.id) null else e.id }) {
                    if (openId == e.id || query.isNotBlank()) {
                        Text(a, style = MaterialTheme.typography.bodyLarge)
                    } else {
                        Text(a.take(80) + if (a.length > 80) "…" else "", style = MaterialTheme.typography.bodyMedium, color = LocalSheetPalette.current.mutedInk)
                    }
                }
            }
        }
    }
}
