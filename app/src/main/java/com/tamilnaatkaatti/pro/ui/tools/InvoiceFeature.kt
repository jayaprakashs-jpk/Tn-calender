package com.tamilnaatkaatti.pro.ui.tools

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tamilnaatkaatti.pro.data.db.InvoiceEntity
import com.tamilnaatkaatti.pro.data.db.InvoiceItemEntity
import com.tamilnaatkaatti.pro.data.prefs.AppLanguage
import com.tamilnaatkaatti.pro.di.AppContainer
import com.tamilnaatkaatti.pro.engine.tools.InvoiceLine
import com.tamilnaatkaatti.pro.engine.tools.InvoiceMath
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

data class DraftLine(val description: String = "", val quantity: String = "1", val rate: String = "")

data class InvoiceDraft(
    val id: Long = 0,
    val number: String,
    val customer: String = "",
    val phone: String = "",
    val address: String = "",
    val date: LocalDate = LocalDate.now(),
    val taxPercent: String = "0",
    val discount: String = "",
    val notes: String = "",
    val lines: List<DraftLine> = listOf(DraftLine()),
) {
    /** Lines that can be priced. Blank rows are ignored. */
    fun validLines(): List<InvoiceLine> = lines.mapNotNull { l ->
        val q = l.quantity.toDoubleOrNull()
        val r = Money.parse(l.rate)
        if (l.description.isBlank() || q == null || q <= 0 || r == null) null else InvoiceLine(l.description.trim(), q, r)
    }

    fun totals() = InvoiceMath.totals(validLines(), Money.parse(discount) ?: 0, taxPercent.toDoubleOrNull() ?: 0.0)
}

data class InvoiceRow(val invoice: InvoiceEntity, val totalPaise: Long)

class InvoiceViewModel(private val container: AppContainer) : ViewModel() {
    private val dao get() = container.database.invoiceDao()

    val invoices: StateFlow<List<InvoiceRow>> = combine(dao.observeInvoices(), dao.observeAllItems()) { invs, items ->
        val byInvoice = items.groupBy { it.invoiceId }
        invs.map { inv ->
            val lines = byInvoice[inv.id].orEmpty().map { InvoiceLine(it.description, it.quantity, it.unitPricePaise) }
            InvoiceRow(inv, InvoiceMath.totals(lines, inv.discountPaise, inv.taxPercent).totalPaise)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val businessName: StateFlow<String> = container.settingsRepository.settings.map { it.businessName }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    val draft = MutableStateFlow<InvoiceDraft?>(null)

    fun setBusinessName(name: String) = viewModelScope.launch { container.settingsRepository.setBusinessName(name) }

    fun newDraft() = viewModelScope.launch {
        val n = dao.count() + 1
        draft.value = InvoiceDraft(number = "INV-${LocalDate.now().year}-${n.toString().padStart(3, '0')}")
    }

    fun openDraft(id: Long) = viewModelScope.launch {
        val inv = dao.getInvoice(id) ?: return@launch
        val items = dao.itemsFor(id)
        draft.value = InvoiceDraft(
            id = inv.id, number = inv.invoiceNumber, customer = inv.customerName, phone = inv.customerPhone, address = inv.customerAddress,
            date = LocalDate.ofEpochDay(inv.dateEpochDay), taxPercent = inv.taxPercent.toString().removeSuffix(".0"),
            discount = if (inv.discountPaise > 0) Money.toInput(inv.discountPaise) else "", notes = inv.notes,
            lines = items.map { DraftLine(it.description, it.quantity.toString().removeSuffix(".0"), Money.toInput(it.unitPricePaise)) }.ifEmpty { listOf(DraftLine()) },
        )
    }

    fun update(change: (InvoiceDraft) -> InvoiceDraft) {
        draft.value = draft.value?.let(change)
    }

    /** Saves the draft with its items replaced in one go. Returns false when the form is incomplete. */
    suspend fun save(): Boolean {
        val d = draft.value ?: return false
        if (d.customer.isBlank() || d.validLines().isEmpty()) return false
        val entity = InvoiceEntity(
            id = d.id, invoiceNumber = d.number.trim(), customerName = d.customer.trim(), customerPhone = d.phone.trim(),
            customerAddress = d.address.trim(), dateEpochDay = d.date.toEpochDay(), taxPercent = d.taxPercent.toDoubleOrNull() ?: 0.0,
            discountPaise = Money.parse(d.discount) ?: 0, notes = d.notes.trim(),
        )
        val db = container.database
        db.inTransaction {
            val newId = dao.upsertInvoice(entity)
            val id = if (d.id == 0L) newId else d.id
            dao.deleteItemsFor(id)
            dao.insertItems(d.validLines().mapIndexed { i, l -> InvoiceItemEntity(invoiceId = id, description = l.description, quantity = l.quantity, unitPricePaise = l.unitPricePaise, position = i) })
            draft.value = d.copy(id = id)
        }
        return true
    }

    fun delete(row: InvoiceRow) = viewModelScope.launch { dao.deleteInvoice(row.invoice) }

    private suspend fun report(id: Long, lang: AppLanguage): PdfReport? {
        val inv = dao.getInvoice(id) ?: return null
        val items = dao.itemsFor(id)
        val lines = items.map { InvoiceLine(it.description, it.quantity, it.unitPricePaise) }
        val t = InvoiceMath.totals(lines, inv.discountPaise, inv.taxPercent)
        val business = container.settingsRepository.settings.first().businessName
        return PdfReport(
            title = business.ifBlank { TS.invoice.text(lang) },
            infoLines = listOfNotNull(
                "${TS.invoiceNo.text(lang)}: ${inv.invoiceNumber}    ${TS.date.text(lang)}: ${Fmt.longDate(LocalDate.ofEpochDay(inv.dateEpochDay), lang)}",
                "${TS.customer.text(lang)}: ${inv.customerName}",
                inv.customerPhone.takeIf { it.isNotBlank() }?.let { "${TS.phone.text(lang)}: $it" },
                inv.customerAddress.takeIf { it.isNotBlank() },
                inv.notes.takeIf { it.isNotBlank() },
            ),
            columns = listOf(
                PdfReport.Column("#", 0.5f),
                PdfReport.Column(TS.item.text(lang), 4f),
                PdfReport.Column(TS.qty.text(lang), 1f, right = true),
                PdfReport.Column(TS.rate.text(lang), 1.6f, right = true),
                PdfReport.Column(TS.amount.text(lang), 1.8f, right = true),
            ),
            rows = lines.mapIndexed { i, l ->
                listOf((i + 1).toString(), l.description, l.quantity.toString().removeSuffix(".0"), Money.format(l.unitPricePaise), Money.format(l.amountPaise))
            },
            totals = listOfNotNull(
                TS.subtotal.text(lang) to Money.format(t.subtotalPaise),
                if (t.discountPaise > 0) TS.discount.text(lang) to "-" + Money.format(t.discountPaise) else null,
                if (t.taxPaise > 0) "${TS.tax.text(lang)} (${inv.taxPercent}%)" to Money.format(t.taxPaise) else null,
                TS.total.text(lang) to Money.format(t.totalPaise),
            ),
            footer = S.appName.text(lang),
        )
    }

    suspend fun exportPdf(context: Context, uri: Uri, id: Long, lang: AppLanguage): Boolean {
        val r = report(id, lang) ?: return false
        FileExport.writePdf(context, uri, r)
        return true
    }

    /** Writes the PDF to the app cache and opens the share sheet (WhatsApp, email and so on). */
    suspend fun sharePdf(context: Context, id: Long, number: String, lang: AppLanguage) {
        val r = report(id, lang) ?: return
        val file = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "share").apply { mkdirs() }
            val f = File(dir, "${number.replace(Regex("[^A-Za-z0-9_-]"), "_")}.pdf")
            f.outputStream().use { r.writeTo(it) }
            f
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, TS.sharePdf.text(lang)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

@Composable
fun InvoiceListScreen(vm: InvoiceViewModel, onOpen: () -> Unit, onBack: () -> Unit) {
    val lang = LocalLanguage.current
    val rows by vm.invoices.collectAsState()
    val business by vm.businessName.collectAsState()
    var businessText by remember(business) { mutableStateOf(business) }
    var deleting by remember { mutableStateOf<InvoiceRow?>(null) }
    ToolScaffold(tr(TS.invoice), onBack, onAdd = { vm.newDraft(); onOpen() }) {
        item {
            TextInput(tr(TS.businessName), businessText, { businessText = it; vm.setBusinessName(it) })
        }
        if (rows.isEmpty()) item { EmptyState() }
        items(rows, key = { it.invoice.id }) { r ->
            InfoCard("${r.invoice.invoiceNumber} · ${r.invoice.customerName}", Modifier.clickable { vm.openDraft(r.invoice.id); onOpen() }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(Fmt.longDate(LocalDate.ofEpochDay(r.invoice.dateEpochDay), lang), modifier = Modifier.weight(1f))
                    Text(Money.format(r.totalPaise))
                    IconButton(onClick = { deleting = r }) { Icon(Icons.Filled.Delete, contentDescription = tr(TS.delete)) }
                }
            }
        }
    }
    deleting?.let { r -> ConfirmDeleteDialog(onDismiss = { deleting = null }, onConfirm = { vm.delete(r) }) }
}

@Composable
fun InvoiceEditScreen(vm: InvoiceViewModel, onBack: () -> Unit) {
    val lang = LocalLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val draft by vm.draft.collectAsState()
    var showErrors by remember { mutableStateOf(false) }
    val d = draft

    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val id = vm.draft.value?.id ?: 0
        if (uri != null && id > 0) scope.launch {
            runCatching { vm.exportPdf(context, uri, id, lang) }
                .onSuccess { toast(context, TS.exported.text(lang)) }.onFailure { toast(context, "${TS.failed.text(lang)}: ${it.message}") }
        }
    }

    ToolScaffold(d?.number ?: tr(TS.newInvoice), onBack, actions = {
        if (d != null && d.id > 0) {
            IconButton(onClick = { scope.launch { vm.sharePdf(context, d.id, d.number, lang) } }) {
                Icon(Icons.Filled.Share, contentDescription = tr(TS.sharePdf))
            }
        }
    }) {
        if (d == null) {
            item { EmptyState() }
            return@ToolScaffold
        }
        item {
            InfoCard(tr(TS.customer)) {
                TextInput(tr(TS.invoiceNo), d.number, { v -> vm.update { it.copy(number = v) } })
                TextInput(tr(TS.customer), d.customer, { v -> vm.update { it.copy(customer = v) } }, isError = showErrors && d.customer.isBlank())
                TextInput(tr(TS.phone), d.phone, { v -> vm.update { it.copy(phone = v) } }, keyboard = KeyboardType.Phone)
                TextInput(tr(TS.address), d.address, { v -> vm.update { it.copy(address = v) } }, singleLine = false)
                DateField(tr(TS.date), d.date, { v -> vm.update { it.copy(date = v) } })
            }
        }
        itemsIndexed(d.lines) { index, line ->
            InfoCard("${tr(TS.item)} ${index + 1}") {
                TextInput(tr(TS.item), line.description, { v -> vm.update { it.copy(lines = it.lines.replace(index, line.copy(description = v))) } })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextInput(tr(TS.qty), line.quantity, { v -> vm.update { it.copy(lines = it.lines.replace(index, line.copy(quantity = v))) } },
                        keyboard = KeyboardType.Decimal, modifier = Modifier.width(96.dp))
                    TextInput(tr(TS.rate), line.rate, { v -> vm.update { it.copy(lines = it.lines.replace(index, line.copy(rate = v))) } },
                        keyboard = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                    IconButton(onClick = { vm.update { it.copy(lines = it.lines.filterIndexed { i, _ -> i != index }.ifEmpty { listOf(DraftLine()) }) } }) {
                        Icon(Icons.Filled.Delete, contentDescription = tr(TS.delete))
                    }
                }
            }
        }
        item {
            OutlinedButton(onClick = { vm.update { it.copy(lines = it.lines + DraftLine()) } }, modifier = Modifier.fillMaxWidth()) { Text(tr(TS.addItem)) }
        }
        item {
            val t = d.totals()
            InfoCard(tr(TS.total)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextInput(tr(TS.discount), d.discount, { v -> vm.update { it.copy(discount = v) } }, keyboard = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                    TextInput(tr(TS.taxPercent), d.taxPercent, { v -> vm.update { it.copy(taxPercent = v) } }, keyboard = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                }
                TextInput(tr(TS.notes), d.notes, { v -> vm.update { it.copy(notes = v) } }, singleLine = false)
                TotalsRow(tr(TS.subtotal), Money.format(t.subtotalPaise))
                if (t.discountPaise > 0) TotalsRow(tr(TS.discount), "-" + Money.format(t.discountPaise))
                if (t.taxPaise > 0) TotalsRow(tr(TS.tax), Money.format(t.taxPaise))
                TotalsRow(tr(TS.total), Money.format(t.totalPaise), strong = true)
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    showErrors = true
                    scope.launch {
                        if (vm.save()) toast(context, TS.exported.text(lang)) else toast(context, TS.required.text(lang))
                    }
                }, modifier = Modifier.weight(1f)) { Text(tr(TS.save)) }
                OutlinedButton(
                    onClick = { pdfLauncher.launch("${d.number}.pdf") },
                    enabled = d.id > 0,
                    modifier = Modifier.weight(1f),
                ) { Text(tr(TS.exportPdf)) }
            }
        }
    }
}

private fun <T> List<T>.replace(index: Int, value: T): List<T> = mapIndexed { i, v -> if (i == index) value else v }
