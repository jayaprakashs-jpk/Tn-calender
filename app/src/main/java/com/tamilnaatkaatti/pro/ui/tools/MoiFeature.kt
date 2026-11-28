package com.tamilnaatkaatti.pro.ui.tools

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tamilnaatkaatti.pro.data.db.MoiDirection
import com.tamilnaatkaatti.pro.data.db.MoiEntryEntity
import com.tamilnaatkaatti.pro.data.db.MoiFunctionEntity
import com.tamilnaatkaatti.pro.data.db.MoiFunctionTotal
import com.tamilnaatkaatti.pro.data.prefs.AppLanguage
import com.tamilnaatkaatti.pro.di.AppContainer
import com.tamilnaatkaatti.pro.engine.tools.Csv
import com.tamilnaatkaatti.pro.engine.tools.Money
import com.tamilnaatkaatti.pro.export.FileExport
import com.tamilnaatkaatti.pro.export.PdfReport
import com.tamilnaatkaatti.pro.ui.common.Fmt
import com.tamilnaatkaatti.pro.ui.common.InfoCard
import com.tamilnaatkaatti.pro.ui.i18n.LocalLanguage
import com.tamilnaatkaatti.pro.ui.i18n.S
import com.tamilnaatkaatti.pro.ui.i18n.TS
import com.tamilnaatkaatti.pro.ui.i18n.text
import com.tamilnaatkaatti.pro.ui.i18n.tr
import com.tamilnaatkaatti.pro.ui.theme.LocalSheetPalette
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class MoiFunctionRow(val function: MoiFunctionEntity, val total: MoiFunctionTotal?)

@OptIn(ExperimentalCoroutinesApi::class)
class MoiViewModel(private val container: AppContainer) : ViewModel() {
    private val dao get() = container.database.moiDao()

    val functions: StateFlow<List<MoiFunctionRow>> = combine(dao.observeFunctions(), dao.observeTotals()) { fs, totals ->
        val byId = totals.associateBy { it.functionId }
        fs.map { MoiFunctionRow(it, byId[it.id]) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val selectedId = MutableStateFlow<Long?>(null)

    val selectedFunction: StateFlow<MoiFunctionEntity?> = selectedId.flatMapLatest { id ->
        if (id == null) flowOf(null) else dao.observeFunction(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val entries: StateFlow<List<MoiEntryEntity>> = selectedId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else dao.observeEntries(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun search(query: String): Flow<List<MoiEntryEntity>> = dao.search(query)

    fun saveFunction(f: MoiFunctionEntity) = viewModelScope.launch { dao.upsertFunction(f) }
    fun deleteFunction(f: MoiFunctionEntity) = viewModelScope.launch { dao.deleteFunction(f) }
    fun saveEntry(e: MoiEntryEntity) = viewModelScope.launch { dao.upsertEntry(e) }
    fun deleteEntry(e: MoiEntryEntity) = viewModelScope.launch { dao.deleteEntry(e) }

    private fun header(lang: AppLanguage) = listOf(TS.personName, TS.village, TS.amount, TS.received, TS.notes).map { it.text(lang) }

    suspend fun exportCsv(context: android.content.Context, uri: Uri, f: MoiFunctionEntity, lang: AppLanguage) {
        val rows = dao.entriesFor(f.id).map {
            listOf(it.personName, it.village, Money.toInput(it.amountPaise), if (it.direction == MoiDirection.RECEIVED) TS.received.text(lang) else TS.given.text(lang), it.notes)
        }
        FileExport.writeText(context, uri, Csv.write(header(lang), rows))
    }

    suspend fun exportPdf(context: android.content.Context, uri: Uri, f: MoiFunctionEntity, lang: AppLanguage) {
        val list = dao.entriesFor(f.id)
        val received = list.filter { it.direction == MoiDirection.RECEIVED }.sumOf { it.amountPaise }
        val given = list.filter { it.direction == MoiDirection.GIVEN }.sumOf { it.amountPaise }
        val report = PdfReport(
            title = "${TS.moi.text(lang)}: ${f.title}",
            infoLines = listOfNotNull(
                Fmt.longDate(LocalDate.ofEpochDay(f.functionEpochDay), lang),
                f.place.takeIf { it.isNotBlank() },
                "${list.size} ${TS.entries.text(lang)}",
            ),
            columns = listOf(
                PdfReport.Column("#", 0.5f),
                PdfReport.Column(TS.personName.text(lang), 3f),
                PdfReport.Column(TS.village.text(lang), 2.5f),
                PdfReport.Column(TS.received.text(lang), 1.5f),
                PdfReport.Column(TS.amount.text(lang), 1.8f, right = true),
            ),
            rows = list.mapIndexed { i, e ->
                listOf(
                    (i + 1).toString(), e.personName, e.village,
                    if (e.direction == MoiDirection.RECEIVED) TS.received.text(lang) else TS.given.text(lang),
                    Money.format(e.amountPaise),
                )
            },
            totals = listOf(
                TS.received.text(lang) to Money.format(received),
                TS.given.text(lang) to Money.format(given),
                TS.net.text(lang) to Money.format(received - given),
            ),
            footer = S.appName.text(lang),
        )
        FileExport.writePdf(context, uri, report)
    }
}

@Composable
fun MoiListScreen(vm: MoiViewModel, onOpen: (Long) -> Unit, onBack: () -> Unit) {
    val lang = LocalLanguage.current
    val rows by vm.functions.collectAsState()
    var editing by remember { mutableStateOf<MoiFunctionEntity?>(null) }
    var query by remember { mutableStateOf("") }
    val hits by remember(query) { if (query.isBlank()) flowOf(emptyList()) else vm.search(query.trim()) }.collectAsState(emptyList())

    ToolScaffold(tr(TS.moi), onBack, onAdd = { editing = MoiFunctionEntity(title = "", functionEpochDay = LocalDate.now().toEpochDay()) }) {
        item { TextInput(tr(TS.search), query, { query = it }) }
        if (query.isNotBlank()) {
            items(hits, key = { "hit${it.id}" }) { e ->
                val fn = rows.firstOrNull { it.function.id == e.functionId }?.function
                InfoCard(e.personName, Modifier.clickable { vm.selectedId.value = e.functionId; onOpen(e.functionId) }) {
                    Text("${e.village} · ${Money.format(e.amountPaise)} · ${fn?.title.orEmpty()}")
                }
            }
        }
        if (rows.isEmpty()) item { EmptyState() }
        items(rows, key = { it.function.id }) { row ->
            val t = row.total
            InfoCard(row.function.title, Modifier.clickable { vm.selectedId.value = row.function.id; onOpen(row.function.id) }) {
                Text(Fmt.longDate(LocalDate.ofEpochDay(row.function.functionEpochDay), lang) + if (row.function.place.isNotBlank()) " · ${row.function.place}" else "")
                TotalsRow("${t?.entryCount ?: 0} ${tr(TS.entries)}", Money.format(t?.receivedPaise ?: 0), strong = true)
                if ((t?.givenPaise ?: 0) > 0) TotalsRow(tr(TS.given), Money.format(t?.givenPaise ?: 0))
            }
        }
    }

    editing?.let { f -> FunctionDialog(f, onDismiss = { editing = null }, onSave = { vm.saveFunction(it); editing = null }) }
}

@Composable
private fun FunctionDialog(initial: MoiFunctionEntity, onDismiss: () -> Unit, onSave: (MoiFunctionEntity) -> Unit) {
    var title by remember { mutableStateOf(initial.title) }
    var place by remember { mutableStateOf(initial.place) }
    var date by remember { mutableStateOf(LocalDate.ofEpochDay(initial.functionEpochDay)) }
    var notes by remember { mutableStateOf(initial.notes) }
    var error by remember { mutableStateOf(false) }
    FormDialog(tr(TS.newFunction), onDismiss, onSave = {
        if (title.isBlank()) error = true
        else onSave(initial.copy(title = title.trim(), place = place.trim(), functionEpochDay = date.toEpochDay(), notes = notes.trim()))
    }) {
        TextInput(tr(TS.functionName), title, { title = it; error = false }, isError = error)
        TextInput(tr(TS.place), place, { place = it })
        DateField(tr(TS.date), date, { date = it })
        TextInput(tr(TS.notes), notes, { notes = it }, singleLine = false)
    }
}

@Composable
fun MoiDetailScreen(vm: MoiViewModel, onBack: () -> Unit) {
    val lang = LocalLanguage.current
    val pal = LocalSheetPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val function by vm.selectedFunction.collectAsState()
    val entries by vm.entries.collectAsState()
    var editing by remember { mutableStateOf<MoiEntryEntity?>(null) }
    var deleting by remember { mutableStateOf<MoiEntryEntity?>(null) }
    var deletingFunction by remember { mutableStateOf(false) }
    var editingFunction by remember { mutableStateOf(false) }
    val f = function

    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null && f != null) scope.launch {
            runCatching { vm.exportCsv(context, uri, f, lang) }
                .onSuccess { toast(context, TS.exported.text(lang)) }.onFailure { toast(context, "${TS.failed.text(lang)}: ${it.message}") }
        }
    }
    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null && f != null) scope.launch {
            runCatching { vm.exportPdf(context, uri, f, lang) }
                .onSuccess { toast(context, TS.exported.text(lang)) }.onFailure { toast(context, "${TS.failed.text(lang)}: ${it.message}") }
        }
    }

    ToolScaffold(
        f?.title ?: tr(TS.moi), onBack,
        onAdd = f?.let { fn -> { editing = MoiEntryEntity(functionId = fn.id, personName = "", amountPaise = 0) } },
        actions = {
            if (f != null) IconButton(onClick = { deletingFunction = true }) { Icon(Icons.Filled.Delete, contentDescription = tr(TS.delete)) }
        },
    ) {
        if (f == null) {
            item { EmptyState() }
            return@ToolScaffold
        }
        val received = entries.filter { it.direction == MoiDirection.RECEIVED }.sumOf { it.amountPaise }
        val given = entries.filter { it.direction == MoiDirection.GIVEN }.sumOf { it.amountPaise }
        item {
            InfoCard(Fmt.longDate(LocalDate.ofEpochDay(f.functionEpochDay), lang), Modifier.clickable { editingFunction = true }) {
                if (f.place.isNotBlank()) Text(f.place)
                TotalsRow(tr(TS.received), Money.format(received), strong = true)
                TotalsRow(tr(TS.given), Money.format(given))
                TotalsRow(tr(TS.net), Money.format(received - given), strong = true)
                Text("${entries.size} ${tr(TS.entries)}", color = pal.mutedInk)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val safe = f.title.replace(Regex("[^A-Za-z0-9\\u0B80-\\u0BFF]+"), "_")
                    OutlinedButton(onClick = { csvLauncher.launch("moi_$safe.csv") }) { Text(tr(TS.exportCsv)) }
                    OutlinedButton(onClick = { pdfLauncher.launch("moi_$safe.pdf") }) { Text(tr(TS.exportPdf)) }
                }
            }
        }
        if (entries.isEmpty()) item { EmptyState() }
        items(entries, key = { it.id }) { e ->
            Row(
                Modifier.fillMaxWidth().clickable { editing = e }.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(e.personName, fontWeight = FontWeight.SemiBold)
                    if (e.village.isNotBlank()) Text(e.village, style = MaterialTheme.typography.bodySmall, color = pal.mutedInk)
                }
                Text(
                    (if (e.direction == MoiDirection.GIVEN) "− " else "") + Money.format(e.amountPaise),
                    fontWeight = FontWeight.Bold,
                    color = if (e.direction == MoiDirection.GIVEN) pal.bad else pal.good,
                )
                IconButton(onClick = { deleting = e }) { Icon(Icons.Filled.Delete, contentDescription = tr(TS.delete)) }
            }
        }
    }

    editing?.let { e -> EntryDialog(e, onDismiss = { editing = null }, onSave = { vm.saveEntry(it); editing = null }) }
    deleting?.let { e -> ConfirmDeleteDialog(onDismiss = { deleting = null }, onConfirm = { vm.deleteEntry(e) }) }
    if (deletingFunction && f != null) {
        ConfirmDeleteDialog(onDismiss = { deletingFunction = false }, onConfirm = { vm.deleteFunction(f); onBack() })
    }
    if (editingFunction && f != null) {
        FunctionDialog(f, onDismiss = { editingFunction = false }, onSave = { vm.saveFunction(it); editingFunction = false })
    }
}

@Composable
private fun EntryDialog(initial: MoiEntryEntity, onDismiss: () -> Unit, onSave: (MoiEntryEntity) -> Unit) {
    var name by remember { mutableStateOf(initial.personName) }
    var village by remember { mutableStateOf(initial.village) }
    var amount by remember { mutableStateOf(if (initial.amountPaise > 0) Money.toInput(initial.amountPaise) else "") }
    var direction by remember { mutableStateOf(initial.direction) }
    var notes by remember { mutableStateOf(initial.notes) }
    var nameError by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf(false) }
    FormDialog(tr(TS.add), onDismiss, onSave = {
        val paise = Money.parse(amount)
        nameError = name.isBlank()
        amountError = paise == null || paise == 0L
        if (!nameError && !amountError && paise != null) {
            onSave(initial.copy(personName = name.trim(), village = village.trim(), amountPaise = paise, direction = direction, notes = notes.trim()))
        }
    }) {
        TextInput(tr(TS.personName), name, { name = it; nameError = false }, isError = nameError)
        TextInput(tr(TS.village), village, { village = it })
        TextInput(tr(TS.amount), amount, { amount = it; amountError = false }, keyboard = KeyboardType.Decimal, isError = amountError)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = direction == MoiDirection.RECEIVED, onClick = { direction = MoiDirection.RECEIVED }, label = { Text(tr(TS.received)) })
            FilterChip(selected = direction == MoiDirection.GIVEN, onClick = { direction = MoiDirection.GIVEN }, label = { Text(tr(TS.given)) })
        }
        TextInput(tr(TS.notes), notes, { notes = it }, singleLine = false)
    }
}
