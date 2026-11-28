package com.tamilnaatkaatti.pro.ui.tools

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.tamilnaatkaatti.pro.ui.common.Fmt
import com.tamilnaatkaatti.pro.ui.i18n.LocalLanguage
import com.tamilnaatkaatti.pro.ui.i18n.S
import com.tamilnaatkaatti.pro.ui.i18n.TS
import com.tamilnaatkaatti.pro.ui.i18n.tr
import com.tamilnaatkaatti.pro.ui.theme.LocalSheetPalette
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

object ToolRoutes {
    const val HUB = "tools"
    const val MOI = "tools/moi"
    const val MOI_DETAIL = "tools/moi/detail"
    const val CHIT = "tools/chit"
    const val CHIT_DETAIL = "tools/chit/detail"
    const val INVOICE = "tools/invoice"
    const val INVOICE_EDIT = "tools/invoice/edit"
    const val AGE = "tools/age"
    const val EXPIRY = "tools/expiry"
    const val WATER = "tools/water"
    const val NOTES = "tools/notes"
    const val SOUNDS = "tools/sounds"
    const val BACKUP = "tools/backup"
}

/** ViewModel factory for a ViewModel built from a lambda. */
inline fun <reified VM : ViewModel> lambdaFactory(crossinline create: () -> VM): ViewModelProvider.Factory =
    viewModelFactory { initializer { create() } }

fun toast(context: Context, text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

/** Screen frame for the tools: coloured top bar, back arrow, optional + button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolScaffold(
    title: String,
    onBack: (() -> Unit)?,
    onAdd: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr(S.back)) }
                },
                actions = actions,
            )
        },
        floatingActionButton = {
            if (onAdd != null) FloatingActionButton(onClick = onAdd) { Icon(Icons.Filled.Add, contentDescription = tr(TS.add)) }
        },
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content,
        )
    }
}

@Composable
fun TextInput(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    keyboard: KeyboardType = KeyboardType.Text,
    isError: Boolean = false,
    singleLine: Boolean = true,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        isError = isError,
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        modifier = modifier,
        supportingText = if (isError) ({ Text(tr(TS.required)) }) else null,
    )
}

/** A button that shows a date and opens the date picker. Any year in [years] can be picked. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(label: String, date: LocalDate, onChange: (LocalDate) -> Unit, years: IntRange = 1900..2100) {
    var open by remember { mutableStateOf(false) }
    val lang = LocalLanguage.current
    Column(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = LocalSheetPalette.current.mutedInk)
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) { Text(Fmt.longDate(date, lang)) }
    }
    if (open) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            yearRange = years,
        )
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    open = false
                }) { Text(tr(S.ok)) }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text(tr(S.cancel)) } },
        ) { DatePicker(state = state) }
    }
}

/** Dialog with a scrolling form body and Save / Cancel. */
@Composable
fun FormDialog(title: String, onDismiss: () -> Unit, onSave: () -> Unit, body: @Composable ColumnScope.() -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp), content = body)
        },
        confirmButton = { TextButton(onClick = onSave) { Text(tr(TS.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr(S.cancel)) } },
    )
}

@Composable
fun ConfirmDeleteDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(TS.confirmDelete)) },
        confirmButton = { TextButton(onClick = { onConfirm(); onDismiss() }) { Text(tr(TS.delete), color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr(S.cancel)) } },
    )
}

@Composable
fun EmptyState() {
    Text(tr(TS.empty), color = LocalSheetPalette.current.mutedInk, modifier = Modifier.padding(vertical = 24.dp))
}

@Composable
fun TotalsRow(label: String, value: String, strong: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontWeight = if (strong) FontWeight.Bold else FontWeight.Normal)
        Text(value, fontWeight = if (strong) FontWeight.Bold else FontWeight.SemiBold)
    }
}
