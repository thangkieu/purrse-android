@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.thangkieu.purrse.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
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
import com.thangkieu.purrse.core.Store
import com.thangkieu.purrse.core.Tx
import com.thangkieu.purrse.core.TxKind
import com.thangkieu.purrse.core.replace
import com.thangkieu.purrse.data.Repo
import java.time.YearMonth

@Composable
fun PurrseSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding()) {
            content()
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
        properties = androidx.compose.material3.ModalBottomSheetProperties(shouldDismissOnBackPress = false),
    ) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.94f).imePadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close") }
            }
            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                content()
            }
        }
    }
    androidx.activity.compose.BackHandler(onBack = onClose)
}

// ---------------- One transaction ----------------

@Composable
fun TxSheet(repo: Repo, s: Store, id: String, toast: (String) -> Unit, onClose: () -> Unit) {
    val t = s.txs.firstOrNull { it.id == id }
    if (t == null) { LaunchedEffect(Unit) { onClose() }; return }
    val l = repo.ledger
    var editing by remember { mutableStateOf(false) }
    var checkText by remember(id) { mutableStateOf(Money.editText(t.amount)) }
    var showAlert by remember { mutableStateOf(false) }

    if (editing) {
        FixedSheet("Edit", onClose = { editing = false }) {
            TxEditor(s, t, onSave = { nt -> repo.launchUpdate { it.replace(nt) }; editing = false; toast("Saved") }, onDelete = {
                repo.launchUpdate { st -> st.copy(txs = st.txs.filter { it.id != t.id }) }
                toast("Deleted")
                onClose()
            })
        }
        return
    }

    PurrseSheet(onClose) {
        val cat = s.categories.firstOrNull { it.id == t.categoryId }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (cat != null && t.kind == TxKind.SPEND) ItemIcon(cat.icon, cat.name, parseColor(cat.color), 48.dp)
            else Avatar(txTitle(s, t), parseColor("#0F766E"), 48.dp)
            HGap()
            Column(Modifier.weight(1f)) {
                Text(txTitle(s, t), style = MaterialTheme.typography.titleLarge)
                Muted("${txAccounts(s, t)} · ${whenText(t.time)}")
            }
            Text(Money.format(t.amount), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }
        if (t.source.isNotEmpty()) { Gap(8.dp); Muted(t.source) }
        if (t.alertText.isNotEmpty()) {
            TextButton(onClick = { showAlert = !showAlert }) { Text(if (showAlert) "Hide the alert" else "Show the alert") }
            AnimatedVisibility(showAlert) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer) { Text(t.alertText, Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall) }
            }
        }

        if (l.isWrongAccount(s, t)) {
            val acc = s.accounts.first { it.id == t.accountId }
            val meant = l.accountMeantFor(s, t.categoryId)
            Gap()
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
                    if (meant != null) Muted("Counting it under ${meant.name} moves it to that account's spending and balance.")
                }
            }
        }

        if (t.checkAmount) {
            Gap()
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                Column(Modifier.padding(12.dp)) {
                    Text("Same as last time? Change it if the bill differs.")
                    Gap(8.dp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AmountField(checkText, { checkText = it }, modifier = Modifier.weight(1f))
                        HGap(8.dp)
                        Button(onClick = {
                            val a = Money.parse(checkText) ?: return@Button
                            repo.launchUpdate { it.replace(t.copy(amount = a, checkAmount = false)) }
                            toast("Amount confirmed")
                        }, shapes = ButtonDefaults.shapes()) { Text("Confirm") }
                    }
                }
            }
        }

        if (t.kind == TxKind.TRANSFER && (t.toAccountId == null || t.accountId == null)) {
            Gap()
            PickField(
                if (t.toAccountId == null) "Where did it go?" else "Where did it come from?",
                accountPicks(s).filter { it.value != (t.accountId ?: t.toAccountId) }, null,
                { other -> repo.launchUpdate { st -> st.replace(if (t.toAccountId == null) t.copy(toAccountId = other) else t.copy(accountId = other)) } },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (t.accountId != null) TextButton(onClick = { repo.launchUpdate { it.replace(t.copy(kind = TxKind.SPEND, toAccountId = null)) } }) { Text("It's spending") }
                if (t.toAccountId != null) TextButton(onClick = { repo.launchUpdate { it.replace(t.copy(kind = TxKind.INCOME, accountId = t.toAccountId, toAccountId = null)) } }) { Text("It's money in") }
            }
        }

        if (t.kind == TxKind.SPEND) {
            Gap()
            PickField("Category", categoryPicks(s), t.categoryId, { c -> repo.launchUpdate { it.replace(t.copy(categoryId = c)) } })
        }

        var note by remember(id) { mutableStateOf(t.note) }
        Gap()
        Field(note, { note = it }, "Note", placeholder = "Add a note")
        Gap()
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { if (note != t.note) repo.launchUpdate { it.replace(t.copy(note = note)) }; onClose() }, shapes = ButtonDefaults.shapes()) { Text("Done") }
            OutlinedButton(onClick = { editing = true }, shapes = ButtonDefaults.shapes()) { Text("Edit") }
        }
    }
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
    if (kind == TxKind.SPEND || kind == TxKind.INCOME || kind == TxKind.TRANSFER) {
        Segmented(listOf(TxKind.SPEND to "Spending", TxKind.INCOME to "Money in", TxKind.TRANSFER to "Transfer"), kind, { kind = it })
    }
    AmountField(amount, { amount = it })
    if (kind != TxKind.TRANSFER) Field(where, { where = it }, "Where")
    PickField(if (kind == TxKind.TRANSFER) "From" else if (kind == TxKind.INCOME) "Into" else "Paid with", accountPicks(s), acc, { acc = it })
    if (kind == TxKind.TRANSFER) PickField("To", accountPicks(s).filter { it.value != acc }, to, { to = it })
    if (kind == TxKind.SPEND) PickField("Category", categoryPicks(s), cat, { cat = it })
    DateTimeField("Date", time, { time = it })
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = {
            val a = Money.parse(amount) ?: return@Button
            val signed = if (t.kind == TxKind.UNTRACKED && t.amount < 0) -a else a
            onSave(t.copy(kind = kind, amount = signed, merchant = where, accountId = acc, toAccountId = if (kind == TxKind.TRANSFER) to else null,
                categoryId = if (kind == TxKind.SPEND) cat else null, checkAmount = false, time = time))
        }, shapes = ButtonDefaults.shapes()) { Text("Save") }
        TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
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
    val l = repo.ledger
    val cents = Money.parse(amount)
    val plan = l.planStatus(s, YearMonth.now()).firstOrNull { !it.done && it.move.fromId == acc && it.move.toId == to && (cents == null || it.move.amount == cents) }

    FixedSheet("Add", onClose) {
        Segmented(listOf(TxKind.SPEND to "Spending", TxKind.TRANSFER to "Transfer", TxKind.INCOME to "Money in"), kind, { kind = it })
        AmountField(amount, { amount = it })
        if (kind != TxKind.TRANSFER) Field(where, { where = it; if (kind == TxKind.SPEND && cat == null) cat = l.categoryFor(s, it) }, if (kind == TxKind.SPEND) "Where" else "From whom")
        if (s.accounts.isEmpty()) Muted("Add an account in Settings first.")
        PickField(when (kind) { TxKind.TRANSFER -> "From"; TxKind.INCOME -> "Into"; else -> "Paid with" }, accountPicks(s), acc, { acc = it })
        if (kind == TxKind.TRANSFER) {
            PickField("To", accountPicks(s).filter { it.value != acc }, to, { to = it })
            Muted(if (plan != null) "This ticks your planned ${accountName(s, acc)} → ${accountName(s, to)} move." else "Moves between your own accounts never count as spending.")
        }
        if (kind == TxKind.SPEND) PickField("Category", categoryPicks(s), cat, { cat = it })
        DateTimeField("Date", time, { time = it })
        Field(note, { note = it }, "Note (optional)")
        Button(
            onClick = {
                val a = cents ?: return@Button
                val tx = Tx(
                    Repo.newId(), kind, a, time, acc, if (kind == TxKind.TRANSFER) to else null, merchant = where,
                    categoryId = if (kind == TxKind.SPEND) cat else null, note = note, source = "Added by you",
                    planId = if (kind == TxKind.TRANSFER) plan?.move?.id else null,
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

// ---------------- One account ----------------

@Composable
fun AccountSheet(repo: Repo, s: Store, id: String, nav: Nav, toast: (String) -> Unit, openTx: (String) -> Unit, onClose: () -> Unit) {
    val a = s.accounts.firstOrNull { it.id == id }
    if (a == null) { LaunchedEffect(Unit) { onClose() }; return }
    val l = repo.ledger
    val p = l.period(YearMonth.now())
    var real by remember { mutableStateOf("") }
    PurrseSheet(onClose) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ItemIcon(a.icon, a.name, parseColor(a.color), 48.dp)
            HGap()
            Column(Modifier.weight(1f)) {
                Text(a.name, style = MaterialTheme.typography.titleLarge)
                Muted(a.job.ifEmpty { typeLabel(a.type) })
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(Money.format(l.balance(s, a.id)), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Muted(updatedText(l.lastUpdated(s, a.id)))
            }
        }
        Gap()
        SectionCard {
            InfoRow("Monthly limit", a.monthlyLimit?.let { "${Money.short(l.spent(s, p, a.id))} of ${Money.short(it)}" } ?: "None")
            InfoRow("Meant for", if (a.meantFor.isEmpty()) "Anything" else a.meantFor.mapNotNull { c -> s.categories.firstOrNull { it.id == c }?.name }.joinToString(", "))
            InfoRow("Card digits", if (a.last4.isEmpty()) "None" else a.last4.joinToString(", ") { "··$it" })
            if (a.billFromId != null) InfoRow("Bill paid from", accountName(s, a.billFromId))
        }
        Label("Set the real balance")
        Row(verticalAlignment = Alignment.CenterVertically) {
            AmountField(real, { real = it }, label = "Balance in your bank app", modifier = Modifier.weight(1f))
            HGap(8.dp)
            Button(onClick = {
                val v = Money.parse(real) ?: return@Button
                val signed = if (a.type == AccountType.CARD) -v else v
                repo.launchUpdate { st -> l.setRealBalance(st, a.id, signed, System.currentTimeMillis(), Repo.newId()) }
                real = ""
                toast("Balance set")
            }, shapes = ButtonDefaults.shapes()) { Text("Set") }
        }
        Muted((if (a.type == AccountType.CARD) "For a card, enter what you owe. " else "") + "Any gap is saved as untracked (interest, cashback, fees). It never counts as spending.")
        Label("Latest here")
        val latest = s.txs.filter { it.accountId == a.id || it.toAccountId == a.id }.sortedByDescending { it.time }.take(6)
        if (latest.isEmpty()) Muted("Nothing yet.")
        latest.forEach { t -> TxRow(s, t) { openTx(t.id) }; Gap(6.dp) }
        Gap()
        FilledTonalButton(onClick = { onClose(); nav.push(Screen.AccountEdit(a.id)) }, shapes = ButtonDefaults.shapes()) { Text("Edit account") }
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Medium)
    }
}

// ---------------- Month overview ----------------

@Composable
fun OverviewSheet(repo: Repo, s: Store, ym: YearMonth, onClose: () -> Unit) {
    val o = repo.ledger.overview(s, ym)
    val last = monthName(ym.minusMonths(1))
    PurrseSheet(onClose) {
        Text("${monthName(ym)} overview", style = MaterialTheme.typography.titleLarge)
        Gap()
        SectionCard {
            InfoRow("Money in", Money.format(o.moneyIn))
            InfoRow("Spent", Money.format(o.spent))
            InfoRow("Spent in $last", Money.format(o.spentLastMonth))
            InfoRow("Moved between accounts", Money.format(o.moved))
            InfoRow("Untracked", Money.format(o.untracked, sign = true))
        }
        Label("Each account this month")
        SectionCard {
            o.accountChanges.forEach { (a, c) -> InfoRow(a.name, Money.format(c, sign = true)) }
            if (o.accountChanges.isEmpty()) Muted("No accounts yet.")
        }
        Label("Categories vs $last")
        SectionCard {
            o.categories.forEachIndexed { i, (c, now, before) ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ItemIcon(c?.icon, c?.name ?: "?", parseColor(c?.color ?: "#8C8577"), 28.dp)
                    HGap(8.dp)
                    Text(c?.name ?: "No category", Modifier.weight(1f))
                    Text(Money.short(now), fontWeight = FontWeight.Medium)
                    HGap(8.dp)
                    val d = now - before
                    Muted(if (d == 0L) "same" else Money.short(d).let { if (d > 0) "+$it" else it })
                }
            }
            if (o.categories.isEmpty()) Muted("No spending yet.")
        }
        Gap()
        Muted("Balances are estimates from alerts and what you add. Set a real balance on any account when you check your bank.")
    }
}
