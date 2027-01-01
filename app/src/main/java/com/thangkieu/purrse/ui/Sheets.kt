@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.thangkieu.purrse.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.thangkieu.purrse.core.AccountType
import com.thangkieu.purrse.core.Money
import com.thangkieu.purrse.core.format
import com.thangkieu.purrse.core.short
import com.thangkieu.purrse.core.Store
import com.thangkieu.purrse.core.Tx
import com.thangkieu.purrse.core.TxKind
import com.thangkieu.purrse.core.replace
import com.thangkieu.purrse.data.Repo
import java.time.YearMonth

@Composable
fun PurrseSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        androidx.compose.runtime.CompositionLocalProvider(LocalCardColor provides MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding()) {
                content()
            }
        }
    }
}

/** A sheet that only closes with its X button: no swipe down, no tap outside. It leaves a gap at the top. */
@Composable
fun FixedSheet(title: String, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { it != SheetValue.Hidden })
    ModalBottomSheet(
        onDismissRequest = {},
        sheetState = state,
        sheetGesturesEnabled = false,
        dragHandle = null,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        properties = androidx.compose.material3.ModalBottomSheetProperties(shouldDismissOnBackPress = false),
    ) {
        // The sheet stops a little below the status bar, so the screen behind shows at the top.
        val density = androidx.compose.ui.platform.LocalDensity.current
        val windowH = with(density) { androidx.compose.ui.platform.LocalWindowInfo.current.containerSize.height.toDp() }
        val statusTop = androidx.compose.foundation.layout.WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        // The sheet adds the navigation bar's height under its content, so take it off too, or the gap disappears.
        val navBottom = androidx.compose.foundation.layout.WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        // Back closes it. This sits inside the sheet, because the sheet has its own window that gets the Back press.
        androidx.activity.compose.BackHandler(onBack = onClose)
        Column(Modifier.fillMaxWidth().height(windowH - statusTop - navBottom - 40.dp).imePadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close") }
            }
            androidx.compose.runtime.CompositionLocalProvider(LocalCardColor provides MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    content()
                }
            }
        }
    }
}

// ---------------- One transaction ----------------

/** Tapping a transaction opens its edit form straight away, with Delete and Save at the bottom right. */
@Composable
fun TxSheet(repo: Repo, s: Store, id: String, toast: (String) -> Unit, onClose: () -> Unit) {
    val t = s.txs.firstOrNull { it.id == id }
    if (t == null) { LaunchedEffect(Unit) { onClose() }; return }
    val l = repo.ledger
    var showAlert by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    FixedSheet("Transaction", onClose) {
        if (t.source.isNotEmpty()) Muted(t.source)
        if (t.alertText.isNotEmpty()) {
            TextButton(onClick = { showAlert = !showAlert }) { Text(if (showAlert) "Hide the alert" else "Show the alert") }
            AnimatedVisibility(showAlert) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer) { Text(t.alertText, Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall) }
            }
        }
        if (l.isWrongAccount(s, t)) {
            val cat = s.categories.firstOrNull { it.id == t.categoryId }
            val acc = s.accounts.first { it.id == t.accountId }
            val meant = l.accountMeantFor(s, t.categoryId)
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
                Column(Modifier.padding(12.dp)) {
                    Text("${cat?.name} isn't what ${acc.name} is for.", color = MaterialTheme.colorScheme.onTertiaryContainer)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { repo.launchUpdate { it.replace(t.copy(wrongAccountOk = true)) } }) { Text("It's fine") }
                        if (meant != null) TextButton(onClick = {
                            repo.launchUpdate { it.replace(t.copy(accountId = meant.id)) }
                            toast("Counted under ${meant.name}")
                        }) { Text("Count under ${meant.name}") }
                    }
                }
            }
        }
        if (t.checkAmount) Muted("Added as a recurring payment. Change the amount if the bill differs, then save.")
        TxEditor(s, t, onSave = { nt -> repo.launchUpdate { it.replace(nt) }; toast("Saved"); onClose() }, onDelete = { confirm = true })
    }
    if (confirm) ConfirmDelete("Delete this transaction?", "${txTitle(s, t)}, ${Money.format(kotlin.math.abs(t.amount), l.currencyOf(s, t.accountId))}. Balances and spending update.", onYes = {
        repo.launchUpdate { st -> st.copy(txs = st.txs.filter { it.id != t.id }) }
        confirm = false
        toast("Deleted")
        onClose()
    }, onNo = { confirm = false })
}

@Composable
private fun TxEditor(s: Store, t: Tx, onSave: (Tx) -> Unit, onDelete: () -> Unit) {
    var kind by remember { mutableStateOf(t.kind) }
    var amount by remember { mutableStateOf(Money.editText(kotlin.math.abs(t.amount))) }
    var where by remember { mutableStateOf(t.merchant) }
    var acc by remember { mutableStateOf(t.accountId) }
    var to by remember { mutableStateOf(t.toAccountId) }
    var cat by remember { mutableStateOf(t.categoryId) }
    var time by remember { mutableLongStateOf(t.time) }
    var note by remember { mutableStateOf(t.note) }
    var received by remember { mutableStateOf(t.toAmount?.let { Money.editText(it) } ?: "") }
    val ledger = com.thangkieu.purrse.core.Ledger()
    val fromCur = ledger.currencyOf(s, acc)
    val toCur = ledger.currencyOf(s, to)
    if (kind == TxKind.SPEND || kind == TxKind.INCOME || kind == TxKind.TRANSFER) {
        Segmented(listOf(TxKind.SPEND to "Spending", TxKind.INCOME to "Money in", TxKind.TRANSFER to "Transfer"), kind, { kind = it })
    }
    AmountField(amount, { amount = it }, label = "${if (kind == TxKind.TRANSFER) "Amount sent" else "Amount"} (${com.thangkieu.purrse.core.Currencies.of(fromCur).symbol})")
    if (kind != TxKind.TRANSFER) Field(where, { where = it }, "Where")
    PickField(if (kind == TxKind.TRANSFER) "From" else if (kind == TxKind.INCOME) "Into" else "Paid with", accountPicks(s), acc, { acc = it })
    if (kind == TxKind.TRANSFER) PickField("To", accountPicks(s).filter { it.value != acc }, to, { to = it })
    if (kind == TxKind.TRANSFER && to != null && fromCur != toCur) ReceivedField(s, Money.parse(amount), fromCur, toCur, received) { received = it }
    if (kind == TxKind.SPEND) PickField("Category", categoryPicks(s), cat, { cat = it })
    DateTimeField("Date", time, { time = it })
    Field(note, { note = it }, "Note", placeholder = "Add a note", multiLine = true)
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
        Button(onClick = {
            val a = Money.parse(amount) ?: return@Button
            val signed = if (t.kind == TxKind.UNTRACKED && t.amount < 0) -a else a
            onSave(t.copy(kind = kind, amount = signed, merchant = where, accountId = acc, toAccountId = if (kind == TxKind.TRANSFER) to else null,
                categoryId = if (kind == TxKind.SPEND) cat else null, checkAmount = false, time = time, note = note,
                toAmount = if (kind == TxKind.TRANSFER && to != null) receivedAmount(s, a, fromCur, toCur, received) else null))
        }, enabled = Money.parse(amount) != null, shapes = ButtonDefaults.shapes()) {
            Icon(Icons.Filled.Check, null, Modifier.size(18.dp))
            HGap(6.dp)
            Text("Save")
        }
    }
}

// ---------------- Add ----------------

@Composable
fun AddSheet(repo: Repo, s: Store, toast: (String) -> Unit, onClose: () -> Unit) {
    var kind by remember { mutableStateOf(TxKind.SPEND) }
    var amount by remember { mutableStateOf("") }
    var where by remember { mutableStateOf("") }
    var acc by remember { mutableStateOf(s.accounts.minByOrNull { it.order }?.id) }
    var to by remember { mutableStateOf<String?>(null) }
    var cat by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf("") }
    var time by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var received by remember { mutableStateOf("") }
    val l = repo.ledger
    val cents = Money.parse(amount)
    val fromCur = l.currencyOf(s, acc)
    val toCur = l.currencyOf(s, to)
    val plan = l.planStatus(s, YearMonth.now()).firstOrNull { !it.done && it.move.fromId == acc && it.move.toId == to && (cents == null || it.move.amount == cents) }

    FixedSheet("Add", onClose) {
        Segmented(listOf(TxKind.SPEND to "Spending", TxKind.TRANSFER to "Transfer", TxKind.INCOME to "Money in"), kind, { kind = it })
        AmountField(amount, { amount = it }, label = "${if (kind == TxKind.TRANSFER) "Amount sent" else "Amount"} (${com.thangkieu.purrse.core.Currencies.of(fromCur).symbol})")
        if (kind != TxKind.TRANSFER) Field(where, { where = it; if (kind == TxKind.SPEND && cat == null) cat = l.categoryFor(s, it) }, if (kind == TxKind.SPEND) "Where" else "From whom")
        if (s.accounts.isEmpty()) Muted("Add an account in Settings first.")
        PickField(when (kind) { TxKind.TRANSFER -> "From"; TxKind.INCOME -> "Into"; else -> "Paid with" }, accountPicks(s), acc, { acc = it })
        if (kind == TxKind.TRANSFER) {
            PickField("To", accountPicks(s).filter { it.value != acc }, to, { to = it })
            if (to != null && fromCur != toCur) ReceivedField(s, cents, fromCur, toCur, received) { received = it }
            Muted(if (plan != null) "This ticks your planned ${accountName(s, acc)} → ${accountName(s, to)} move." else "Moves between your own accounts never count as spending.")
        }
        if (kind == TxKind.SPEND) PickField("Category", categoryPicks(s), cat, { cat = it })
        DateTimeField("Date", time, { time = it })
        Field(note, { note = it }, "Note (optional)", multiLine = true)
        Button(
            onClick = {
                val a = cents ?: return@Button
                val tx = Tx(
                    Repo.newId(), kind, a, time, acc, if (kind == TxKind.TRANSFER) to else null, merchant = where,
                    categoryId = if (kind == TxKind.SPEND) cat else null, note = note, source = "Added by you",
                    planId = if (kind == TxKind.TRANSFER) plan?.move?.id else null,
                    toAmount = if (kind == TxKind.TRANSFER && to != null) receivedAmount(s, a, fromCur, toCur, received) else null,
                )
                repo.launchUpdate { it.copy(txs = it.txs + tx) }
                toast("Added")
                onClose()
            },
            enabled = cents != null && cents > 0 && acc != null && (kind != TxKind.TRANSFER || to != null),
            modifier = Modifier.fillMaxWidth(),
            shapes = ButtonDefaults.shapes(),
        ) { Text(when (kind) { TxKind.TRANSFER -> "Add transfer"; TxKind.INCOME -> "Add money in"; else -> "Add spending" }) }
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Medium)
    }
}
