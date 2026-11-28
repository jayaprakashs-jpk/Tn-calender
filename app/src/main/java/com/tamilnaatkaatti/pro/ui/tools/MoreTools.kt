package com.tamilnaatkaatti.pro.ui.tools

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tamilnaatkaatti.pro.data.db.NoteEntity
import com.tamilnaatkaatti.pro.di.AppContainer
import com.tamilnaatkaatti.pro.engine.backup.BackupFile
import com.tamilnaatkaatti.pro.engine.tools.ToneSynth
import com.tamilnaatkaatti.pro.notify.ToolScheduler
import com.tamilnaatkaatti.pro.ui.common.Fmt
import com.tamilnaatkaatti.pro.ui.common.InfoCard
import com.tamilnaatkaatti.pro.ui.common.InfoRow
import com.tamilnaatkaatti.pro.ui.i18n.LocalLanguage
import com.tamilnaatkaatti.pro.ui.i18n.S
import com.tamilnaatkaatti.pro.ui.i18n.TS
import com.tamilnaatkaatti.pro.ui.i18n.text
import com.tamilnaatkaatti.pro.ui.i18n.tr
import com.tamilnaatkaatti.pro.ui.theme.LocalSheetPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------------- Notes ----------------

@OptIn(ExperimentalCoroutinesApi::class)
class NotesViewModel(private val container: AppContainer) : ViewModel() {
    private val dao get() = container.database.noteDao()

    val date = MutableStateFlow(LocalDate.now())
    val showAll = MutableStateFlow(false)

    val notes: StateFlow<List<NoteEntity>> = combine(date, showAll) { d, all -> d to all }
        .flatMapLatest { (d, all) -> if (all) dao.observeAll() else dao.observeForDay(d.toEpochDay()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun save(note: NoteEntity) = viewModelScope.launch {
        val id = dao.upsert(note.copy(updatedAtMillis = System.currentTimeMillis()))
        val realId = if (note.id == 0L) id else note.id
        val at = note.reminderAtMillis
        if (at != null && !note.isDone) ToolScheduler.scheduleNote(container.appContext, realId, at)
        else ToolScheduler.cancelNote(container.appContext, realId)
    }

    fun toggleDone(note: NoteEntity) = save(note.copy(isDone = !note.isDone))

    fun delete(note: NoteEntity) = viewModelScope.launch {
        dao.delete(note)
        ToolScheduler.cancelNote(container.appContext, note.id)
    }
}

@Composable
fun NotesScreen(vm: NotesViewModel, onBack: () -> Unit) {
    val lang = LocalLanguage.current
    val pal = LocalSheetPalette.current
    val date by vm.date.collectAsState()
    val all by vm.showAll.collectAsState()
    val notes by vm.notes.collectAsState()
    var editing by remember { mutableStateOf<NoteEntity?>(null) }
    var deleting by remember { mutableStateOf<NoteEntity?>(null) }

    ToolScaffold(tr(TS.notesTitle), onBack, onAdd = { editing = NoteEntity(epochDay = date.toEpochDay(), title = "") }) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.date.value = date.minusDays(1) }, enabled = !all) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                }
                Text(
                    if (all) tr(TS.allNotes) else Fmt.longDate(date, lang),
                    modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = { vm.date.value = date.plusDays(1) }, enabled = !all) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !all, onClick = { vm.showAll.value = false }, label = { Text(tr(TS.notesForDay)) })
                FilterChip(selected = all, onClick = { vm.showAll.value = true }, label = { Text(tr(TS.allNotes)) })
                FilterChip(selected = false, onClick = { vm.date.value = LocalDate.now(); vm.showAll.value = false }, label = { Text(tr(S.today)) })
            }
        }
        if (notes.isEmpty()) item { EmptyState() }
        items(notes, key = { it.id }) { n ->
            Row(Modifier.fillMaxWidth().clickable { editing = n }.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                if (n.isTodo) Checkbox(checked = n.isDone, onCheckedChange = { vm.toggleDone(n) })
                Column(Modifier.weight(1f).padding(top = 10.dp)) {
                    Text(
                        n.title, fontWeight = FontWeight.SemiBold,
                        textDecoration = if (n.isDone) TextDecoration.LineThrough else TextDecoration.None,
                    )
                    if (n.body.isNotBlank()) Text(n.body, style = MaterialTheme.typography.bodySmall, color = pal.mutedInk)
                    val meta = listOfNotNull(
                        if (all) Fmt.longDate(LocalDate.ofEpochDay(n.epochDay), lang) else null,
                        n.reminderAtMillis?.let { "⏰ " + reminderText(it) },
                    )
                    if (meta.isNotEmpty()) Text(meta.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = pal.mutedInk)
                }
                IconButton(onClick = { deleting = n }) { Icon(Icons.Filled.Delete, contentDescription = tr(TS.delete)) }
            }
        }
    }

    editing?.let { n -> NoteDialog(n, onDismiss = { editing = null }, onSave = { vm.save(it); editing = null }) }
    deleting?.let { n -> ConfirmDeleteDialog(onDismiss = { deleting = null }, onConfirm = { vm.delete(n) }) }
}

private fun reminderText(millis: Long): String {
    val t = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    return "${t.dayOfMonth}/${t.monthValue}/${t.year} " + t.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteDialog(initial: NoteEntity, onDismiss: () -> Unit, onSave: (NoteEntity) -> Unit) {
    val zone = ZoneId.systemDefault()
    var title by remember { mutableStateOf(initial.title) }
    var body by remember { mutableStateOf(initial.body) }
    var isTodo by remember { mutableStateOf(initial.isTodo) }
    var date by remember { mutableStateOf(LocalDate.ofEpochDay(initial.epochDay)) }
    var hasReminder by remember { mutableStateOf(initial.reminderAtMillis != null) }
    val initialTime = initial.reminderAtMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalTime() } ?: LocalTime.of(9, 0)
    var reminderDate by remember {
        mutableStateOf(initial.reminderAtMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() } ?: LocalDate.ofEpochDay(initial.epochDay))
    }
    var reminderTime by remember { mutableStateOf(initialTime) }
    var pickTime by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }

    FormDialog(tr(TS.newNote), onDismiss, onSave = {
        if (title.isBlank()) {
            error = true
        } else {
            val at = if (hasReminder) reminderDate.atTime(reminderTime).atZone(zone).toInstant().toEpochMilli() else null
            onSave(initial.copy(title = title.trim(), body = body.trim(), isTodo = isTodo, epochDay = date.toEpochDay(), reminderAtMillis = at))
        }
    }) {
        TextInput(tr(TS.title), title, { title = it; error = false }, isError = error)
        TextInput(tr(TS.details), body, { body = it }, singleLine = false)
        DateField(tr(TS.date), date, { date = it })
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = isTodo, onCheckedChange = { isTodo = it })
            Text(tr(TS.isTodo))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = hasReminder, onCheckedChange = { hasReminder = it })
            Text(tr(TS.setReminder))
        }
        if (hasReminder) {
            DateField(tr(TS.reminder), reminderDate, { reminderDate = it })
            OutlinedButton(onClick = { pickTime = true }, modifier = Modifier.fillMaxWidth()) {
                Text(reminderTime.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)))
            }
        }
    }

    if (pickTime) {
        val state = rememberTimePickerState(initialHour = reminderTime.hour, initialMinute = reminderTime.minute, is24Hour = false)
        AlertDialog(
            onDismissRequest = { pickTime = false },
            confirmButton = { TextButton(onClick = { reminderTime = LocalTime.of(state.hour, state.minute); pickTime = false }) { Text(tr(S.ok)) } },
            dismissButton = { TextButton(onClick = { pickTime = false }) { Text(tr(S.cancel)) } },
            text = { TimePicker(state = state) },
        )
    }
}

// ---------------- Devotional sounds ----------------

enum class SoundKind { BELL, OM }

/**
 * Streams synthesised PCM through AudioTrack. Each play replaces the last one.
 * Stopping cancels the writer coroutine and releases the track at once.
 */
class SoundsViewModel : ViewModel() {
    private val _playing = MutableStateFlow<SoundKind?>(null)
    val playing: StateFlow<SoundKind?> = _playing.asStateFlow()
    private val _round = MutableStateFlow(0)
    val round: StateFlow<Int> = _round.asStateFlow()

    private var job: Job? = null
    private var bell: ShortArray? = null
    private var om: ShortArray? = null

    fun play(kind: SoundKind, times: Int) {
        stop()
        job = viewModelScope.launch(Dispatchers.Default) {
            _playing.value = kind
            val samples = when (kind) {
                SoundKind.BELL -> bell ?: ToneSynth.bell(5.0).also { bell = it }
                SoundKind.OM -> om ?: ToneSynth.om(7.0).also { om = it }
            }
            val minBuf = AudioTrack.getMinBufferSize(ToneSynth.SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(
                    AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(ToneSynth.SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(minBuf * 4)
                .build()
            try {
                track.play()
                // Bells are struck every 1.6 s and allowed to ring into each other; Om repeats whole.
                val step = if (kind == SoundKind.BELL) (1.6 * ToneSynth.SAMPLE_RATE).toInt() else samples.size
                val total = step * (times - 1) + samples.size
                val chunk = 4096
                val buffer = ShortArray(chunk)
                var pos = 0
                while (pos < total && isActive) {
                    val n = minOf(chunk, total - pos)
                    for (i in 0 until n) {
                        val t = pos + i
                        var mix = 0
                        var k = maxOf(0, (t - samples.size + step) / step)
                        while (k < times && k * step <= t) {
                            val idx = t - k * step
                            if (idx < samples.size) mix += samples[idx]
                            k++
                        }
                        buffer[i] = mix.coerceIn(-32767, 32767).toShort()
                    }
                    _round.value = minOf(times, pos / step + 1)
                    track.write(buffer, 0, n)
                    pos += n
                }
                // Let the last buffered audio finish before the track is released.
                if (isActive) delay(600)
            } finally {
                runCatching { track.pause(); track.flush() }
                track.release()
                _playing.value = null
                _round.value = 0
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    override fun onCleared() {
        stop()
    }
}

@Composable
fun SoundsScreen(vm: SoundsViewModel, onBack: () -> Unit) {
    val pal = LocalSheetPalette.current
    val playing by vm.playing.collectAsState()
    val round by vm.round.collectAsState()
    var bellTimes by remember { mutableStateOf(3) }
    var omTimes by remember { mutableStateOf(3) }

    ToolScaffold(tr(TS.sounds), onBack) {
        item {
            SoundCard(tr(TS.bell), bellTimes, { bellTimes = it }, playing == SoundKind.BELL, round,
                onPlay = { vm.play(SoundKind.BELL, bellTimes) }, onStop = { vm.stop() })
        }
        item {
            SoundCard(tr(TS.om), omTimes, { omTimes = it }, playing == SoundKind.OM, round,
                onPlay = { vm.play(SoundKind.OM, omTimes) }, onStop = { vm.stop() })
        }
        item { Text(tr(TS.soundNote), style = MaterialTheme.typography.bodySmall, color = pal.mutedInk) }
    }
}

@Composable
private fun SoundCard(title: String, times: Int, onTimes: (Int) -> Unit, isPlaying: Boolean, round: Int, onPlay: () -> Unit, onStop: () -> Unit) {
    InfoCard(title) {
        Text(tr(TS.repeat), style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1, 3, 9, 21).forEach { n -> FilterChip(selected = times == n, onClick = { onTimes(n) }, label = { Text("$n") }) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (isPlaying) {
                Button(onClick = onStop) { Text(tr(TS.stop)) }
                Text("${tr(TS.nowPlaying)} $round / $times")
            } else {
                Button(onClick = onPlay) { Text(tr(TS.play)) }
            }
        }
    }
}

// ---------------- Backup and restore ----------------

class BackupViewModel(private val container: AppContainer) : ViewModel() {
    val pending = MutableStateFlow<Pair<Uri, BackupFile>?>(null)
    val message = MutableStateFlow<String?>(null)

    fun export(uri: Uri, doneText: String, recordsText: String) = viewModelScope.launch {
        message.value = runCatching { container.backupRepository.exportTo(uri) }
            .fold({ "$doneText: $it $recordsText" }, { "✗ ${it.message}" })
    }

    fun inspect(uri: Uri) = viewModelScope.launch {
        runCatching { container.backupRepository.read(uri) }
            .onSuccess { pending.value = uri to it }
            .onFailure { message.value = "✗ ${it.message}" }
    }

    fun confirmRestore(doneText: String, recordsText: String) = viewModelScope.launch {
        val file = pending.value?.second ?: return@launch
        pending.value = null
        message.value = runCatching { container.backupRepository.restore(file) }
            .fold({ "$doneText: $it $recordsText" }, { "✗ ${it.message}" })
    }
}

@Composable
fun BackupScreen(vm: BackupViewModel, onBack: () -> Unit) {
    val lang = LocalLanguage.current
    val pal = LocalSheetPalette.current
    val pending by vm.pending.collectAsState()
    val message by vm.message.collectAsState()
    val createLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.export(uri, TS.backupDone.text(lang), TS.records.text(lang))
    }
    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.inspect(uri)
    }

    ToolScaffold(tr(TS.backup), onBack) {
        item {
            InfoCard(tr(TS.backup)) {
                Text(tr(TS.backupHelp), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { createLauncher.launch("naatkaatti_backup_${LocalDate.now()}.json") }, modifier = Modifier.fillMaxWidth()) {
                    Text(tr(TS.makeBackup))
                }
                OutlinedButton(onClick = { openLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }, modifier = Modifier.fillMaxWidth()) {
                    Text(tr(TS.restoreBackup))
                }
                message?.let { Text(it, fontWeight = FontWeight.SemiBold, color = if (it.startsWith("✗")) pal.bad else pal.good) }
            }
        }
    }

    pending?.let { (_, file) ->
        AlertDialog(
            onDismissRequest = { vm.pending.value = null },
            title = { Text(tr(TS.restoreBackup)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoRow(tr(TS.backupFileFrom), Fmt.longDate(Instant.ofEpochMilli(file.createdAtMillis).atZone(ZoneId.systemDefault()).toLocalDate(), lang))
                    InfoRow(tr(TS.moi), "${file.moiFunctions.size} / ${file.moiEntries.size}")
                    InfoRow(tr(TS.chit), "${file.chitGroups.size}")
                    InfoRow(tr(TS.invoice), "${file.invoices.size}")
                    InfoRow(tr(TS.notesTitle), "${file.notes.size}")
                    InfoRow(tr(TS.expiry), "${file.expiryItems.size}")
                    InfoRow(tr(TS.water), "${file.waterLogs.size}")
                    Text(tr(TS.restoreWarning), color = pal.bad)
                }
            },
            confirmButton = { TextButton(onClick = { vm.confirmRestore(TS.restoreDone.text(lang), TS.records.text(lang)) }) { Text(tr(TS.restoreBackup)) } },
            dismissButton = { TextButton(onClick = { vm.pending.value = null }) { Text(tr(S.cancel)) } },
        )
    }
}

// ---------------- Hub ----------------

@Composable
fun ToolsHubScreen(onOpen: (String) -> Unit) {
    val cards = listOf(
        Triple(TS.moi, TS.moiSub, ToolRoutes.MOI),
        Triple(TS.chit, TS.chitSub, ToolRoutes.CHIT),
        Triple(TS.invoice, TS.invoiceSub, ToolRoutes.INVOICE),
        Triple(TS.notesTitle, TS.notesSub, ToolRoutes.NOTES),
        Triple(TS.expiry, TS.expirySub, ToolRoutes.EXPIRY),
        Triple(TS.water, TS.waterSub, ToolRoutes.WATER),
        Triple(TS.age, TS.ageSub, ToolRoutes.AGE),
        Triple(TS.sounds, TS.soundsSub, ToolRoutes.SOUNDS),
        Triple(TS.backup, TS.backupSub, ToolRoutes.BACKUP),
    )
    ToolScaffold(tr(TS.tools), onBack = null) {
        items(cards, key = { it.third }) { (title, sub, route) ->
            com.tamilnaatkaatti.pro.ui.astro.HubCard(tr(title), tr(sub)) { onOpen(route) }
        }
    }
}
