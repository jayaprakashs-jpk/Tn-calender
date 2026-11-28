package com.tamilnaatkaatti.pro.ui.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tamilnaatkaatti.pro.data.db.ChitGroupEntity
import com.tamilnaatkaatti.pro.data.db.ChitInstallmentEntity
import com.tamilnaatkaatti.pro.di.AppContainer
import com.tamilnaatkaatti.pro.engine.tools.ChitMath
import com.tamilnaatkaatti.pro.engine.tools.Money
import com.tamilnaatkaatti.pro.ui.common.Fmt
import com.tamilnaatkaatti.pro.ui.common.InfoCard
import com.tamilnaatkaatti.pro.ui.i18n.LocalLanguage
import com.tamilnaatkaatti.pro.ui.i18n.TS
import com.tamilnaatkaatti.pro.ui.i18n.tr
import com.tamilnaatkaatti.pro.ui.theme.LocalSheetPalette
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class ChitRow(val group: ChitGroupEntity, val paidMonths: Int, val paidPaise: Long)

@OptIn(ExperimentalCoroutinesApi::class)
class ChitViewModel(private val container: AppContainer) : ViewModel() {
    private val dao get() = container.database.chitDao()

    val groups: StateFlow<List<ChitRow>> = combine(dao.observeGroups(), dao.observeAllInstallments()) { gs, inst ->
        val byGroup = inst.groupBy { it.groupId }
        gs.map { g ->
            val list = byGroup[g.id].orEmpty()
            ChitRow(g, list.count { it.isPaid }, list.filter { it.isPaid }.sumOf { it.paidAmountPaise })
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val selectedId = MutableStateFlow<Long?>(null)

    val selectedGroup: StateFlow<ChitGroupEntity?> = selectedId.flatMapLatest { id ->
        if (id == null) flowOf(null) else dao.observeGroup(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val installments: StateFlow<List<ChitInstallmentEntity>> = selectedId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else dao.observeInstallments(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** A new group gets one row per month, due on the same day of each month. */
    fun createGroup(g: ChitGroupEntity) = viewModelScope.launch {
        val id = dao.upsertGroup(g)
        val start = LocalDate.ofEpochDay(g.startEpochDay)
        dao.insertInstallments((1..g.durationMonths).map { m ->
            ChitInstallmentEntity(groupId = id, monthNumber = m, dueEpochDay = start.plusMonths(m - 1L).toEpochDay(), paidAmountPaise = 0)
        })
    }

    fun deleteGroup(g: ChitGroupEntity) = viewModelScope.launch { dao.deleteGroup(g) }

    fun saveMonth(g: ChitGroupEntity, inst: ChitInstallmentEntity, discountPaise: Long, paid: Boolean, wonByMe: Boolean) = viewModelScope.launch {
        val m = ChitMath.month(g.chitValuePaise, g.memberCount, g.monthlyDuePaise, g.commissionPercent, discountPaise)
        dao.updateInstallment(
            inst.copy(
                auctionAmountPaise = discountPaise,
                dividendPaise = m.dividendPerMemberPaise,
                paidAmountPaise = if (paid) m.payablePaise else 0,
                isPaid = paid,
                paidEpochDay = if (paid) inst.paidEpochDay ?: LocalDate.now().toEpochDay() else null,
                wonByMe = wonByMe,
            ),
        )
    }
}

@Composable
fun ChitListScreen(vm: ChitViewModel, onOpen: () -> Unit, onBack: () -> Unit) {
    val rows by vm.groups.collectAsState()
    var adding by remember { mutableStateOf(false) }
    ToolScaffold(tr(TS.chit), onBack, onAdd = { adding = true }) {
        if (rows.isEmpty()) item { EmptyState() }
        items(rows, key = { it.group.id }) { r ->
            InfoCard(r.group.name, Modifier.clickable { vm.selectedId.value = r.group.id; onOpen() }) {
                TotalsRow(tr(TS.chitValue), Money.format(r.group.chitValuePaise), strong = true)
                TotalsRow(tr(TS.monthlyDue), Money.format(r.group.monthlyDuePaise))
                TotalsRow(tr(TS.monthsPaid), "${r.paidMonths} / ${r.group.durationMonths}")
                TotalsRow(tr(TS.paidSoFar), Money.format(r.paidPaise))
            }
        }
    }
    if (adding) NewChitDialog(onDismiss = { adding = false }, onSave = { vm.createGroup(it); adding = false })
}

@Composable
private fun NewChitDialog(onDismiss: () -> Unit, onSave: (ChitGroupEntity) -> Unit) {
    var name by remember { mutableStateOf("") }
    var organizer by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("") }
    var members by remember { mutableStateOf("20") }
    var months by remember { mutableStateOf("20") }
    var due by remember { mutableStateOf("") }
    var commission by remember { mutableStateOf("5") }
    var start by remember { mutableStateOf(LocalDate.now()) }
    var showErrors by remember { mutableStateOf(false) }

    val valuePaise = Money.parse(value)
    val memberCount = members.toIntOrNull()?.takeIf { it in 2..500 }
    val monthCount = months.toIntOrNull()?.takeIf { it in 1..240 }
    val duePaise = Money.parse(due) ?: if (valuePaise != null && memberCount != null) valuePaise / memberCount else null
    val commissionPct = commission.toDoubleOrNull()?.takeIf { it in 0.0..20.0 }

    FormDialog(tr(TS.newChit), onDismiss, onSave = {
        showErrors = true
        if (name.isNotBlank() && valuePaise != null && valuePaise > 0 && memberCount != null && monthCount != null && duePaise != null && commissionPct != null) {
            onSave(
                ChitGroupEntity(
                    name = name.trim(), organizer = organizer.trim(), chitValuePaise = valuePaise, monthlyDuePaise = duePaise,
                    memberCount = memberCount, durationMonths = monthCount, startEpochDay = start.toEpochDay(), commissionPercent = commissionPct,
                ),
            )
        }
    }) {
        TextInput(tr(TS.chitName), name, { name = it }, isError = showErrors && name.isBlank())
        TextInput(tr(TS.organizer), organizer, { organizer = it })
        TextInput(tr(TS.chitValue), value, { value = it }, keyboard = KeyboardType.Decimal, isError = showErrors && (valuePaise == null || valuePaise == 0L))
        TextInput(tr(TS.members), members, { members = it }, keyboard = KeyboardType.Number, isError = showErrors && memberCount == null)
        TextInput(tr(TS.months), months, { months = it }, keyboard = KeyboardType.Number, isError = showErrors && monthCount == null)
        TextInput(
            tr(TS.monthlyDue) + (duePaise?.let { " · ${Money.format(it)}" } ?: ""), due, { due = it },
            keyboard = KeyboardType.Decimal,
        )
        TextInput(tr(TS.commission), commission, { commission = it }, keyboard = KeyboardType.Decimal, isError = showErrors && commissionPct == null)
        DateField(tr(TS.startDate), start, { start = it })
    }
}

@Composable
fun ChitDetailScreen(vm: ChitViewModel, onBack: () -> Unit) {
    val lang = LocalLanguage.current
    val pal = LocalSheetPalette.current
    val group by vm.selectedGroup.collectAsState()
    val months by vm.installments.collectAsState()
    var editing by remember { mutableStateOf<ChitInstallmentEntity?>(null) }
    var deleting by remember { mutableStateOf(false) }
    val g = group

    ToolScaffold(g?.name ?: tr(TS.chit), onBack, actions = {
        if (g != null) IconButton(onClick = { deleting = true }) { Icon(Icons.Filled.Delete, contentDescription = tr(TS.delete)) }
    }) {
        if (g == null) {
            item { EmptyState() }
            return@ToolScaffold
        }
        item {
            InfoCard(tr(TS.chit)) {
                if (g.organizer.isNotBlank()) Text(g.organizer, color = pal.mutedInk)
                TotalsRow(tr(TS.chitValue), Money.format(g.chitValuePaise), strong = true)
                TotalsRow(tr(TS.members), g.memberCount.toString())
                TotalsRow(tr(TS.monthlyDue), Money.format(g.monthlyDuePaise))
                TotalsRow(tr(TS.commission), "${g.commissionPercent}%")
                TotalsRow(tr(TS.paidSoFar), Money.format(months.filter { it.isPaid }.sumOf { it.paidAmountPaise }), strong = true)
                TotalsRow(tr(TS.dividendSoFar), Money.format(months.filter { it.isPaid }.sumOf { it.dividendPaise }))
                TotalsRow(tr(TS.monthsPaid), "${months.count { it.isPaid }} / ${g.durationMonths}")
                Text(tr(TS.chitHelp), style = MaterialTheme.typography.bodySmall, color = pal.mutedInk)
            }
        }
        items(months, key = { it.id }) { m ->
            Row(
                Modifier.fillMaxWidth().clickable { editing = m }.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("${tr(TS.month)} ${m.monthNumber} · ${Fmt.shortDate(LocalDate.ofEpochDay(m.dueEpochDay), lang)} ${LocalDate.ofEpochDay(m.dueEpochDay).year}", fontWeight = FontWeight.SemiBold)
                    if (m.auctionAmountPaise > 0) {
                        Text("${tr(TS.dividend)}: ${Money.format(m.dividendPaise)}", style = MaterialTheme.typography.bodySmall, color = pal.mutedInk)
                    }
                }
                if (m.wonByMe) Icon(Icons.Filled.Star, contentDescription = tr(TS.wonByMe), tint = pal.accent)
                Text(
                    if (m.isPaid) "${tr(TS.paid)} ${Money.format(m.paidAmountPaise)}" else tr(TS.notPaid),
                    color = if (m.isPaid) pal.good else pal.bad,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }

    val e = editing
    if (e != null && g != null) MonthDialog(g, e, onDismiss = { editing = null }, onSave = { d, p, w -> vm.saveMonth(g, e, d, p, w); editing = null })
    if (deleting && g != null) ConfirmDeleteDialog(onDismiss = { deleting = false }, onConfirm = { vm.deleteGroup(g); onBack() })
}

@Composable
private fun MonthDialog(g: ChitGroupEntity, m: ChitInstallmentEntity, onDismiss: () -> Unit, onSave: (Long, Boolean, Boolean) -> Unit) {
    var discount by remember { mutableStateOf(if (m.auctionAmountPaise > 0) Money.toInput(m.auctionAmountPaise) else "") }
    var paid by remember { mutableStateOf(m.isPaid) }
    var won by remember { mutableStateOf(m.wonByMe) }
    val discountPaise = if (discount.isBlank()) 0L else Money.parse(discount)
    val calc = ChitMath.month(g.chitValuePaise, g.memberCount, g.monthlyDuePaise, g.commissionPercent, discountPaise ?: 0)
    FormDialog("${tr(TS.month)} ${m.monthNumber}", onDismiss, onSave = { if (discountPaise != null) onSave(discountPaise, paid, won) }) {
        TextInput(tr(TS.auctionDiscount), discount, { discount = it }, keyboard = KeyboardType.Decimal, isError = discountPaise == null)
        TotalsRow(tr(TS.dividend), Money.format(calc.dividendPerMemberPaise))
        TotalsRow(tr(TS.payable), Money.format(calc.payablePaise), strong = true)
        TotalsRow(tr(TS.prize), Money.format(calc.prizePaise))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Checkbox(checked = paid, onCheckedChange = { paid = it })
            Text(tr(TS.paid))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Checkbox(checked = won, onCheckedChange = { won = it })
            Text(tr(TS.wonByMe))
        }
    }
}
