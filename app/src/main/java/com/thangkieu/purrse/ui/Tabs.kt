@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.thangkieu.purrse.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thangkieu.purrse.core.Account
import com.thangkieu.purrse.core.AccountType
import com.thangkieu.purrse.core.Money
import com.thangkieu.purrse.core.NeedKind
import com.thangkieu.purrse.core.Store
import com.thangkieu.purrse.core.Tx
import com.thangkieu.purrse.core.TxKind
import com.thangkieu.purrse.data.Repo
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val listPad = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp)

fun monthName(ym: YearMonth): String = ym.format(DateTimeFormatter.ofPattern("MMMM", Locale.ENGLISH))

fun accountName(s: Store, id: String?): String = s.accounts.firstOrNull { it.id == id }?.name ?: "No account"

fun typeLabel(t: AccountType) = when (t) {
    AccountType.BANK -> "Bank"
    AccountType.CARD -> "Credit card"
    AccountType.CASH -> "Cash"
    AccountType.INVEST -> "Investing"
}

// ---------------- Accounts ----------------

@Composable
fun AccountsTab(repo: Repo, s: Store, ym: YearMonth, nav: Nav, setSheet: (Sheet?) -> Unit, modifier: Modifier) {
    val l = repo.ledger
    val p = l.period(ym)
    val now = System.currentTimeMillis()
    val needs = l.needsYou(s, now)
    LazyColumn(modifier.fillMaxWidth(), contentPadding = listPad, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    Text("Across all accounts (estimated)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(Money.format(l.total(s)), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    val o = l.overview(s, ym)
                    Text(
                        "${monthName(ym)}: ${Money.short(o.moneyIn)} in, ${Money.short(o.spent)} spent, ${Money.short(o.moved)} moved",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Gap(12.dp)
                    FilledTonalButton(onClick = { setSheet(Sheet.Overview) }, shapes = ButtonDefaults.shapes()) { Text("${monthName(ym)} overview") }
                }
            }
        }
        if (needs.isNotEmpty()) item {
            SectionCard(title = "Needs you") {
                needs.forEachIndexed { i, n ->
                    if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            when (n.kind) {
                                NeedKind.INBOX -> nav.push(Screen.Inbox)
                                NeedKind.LIMIT -> setSheet(Sheet.AccountDetail(n.refId!!))
                                else -> setSheet(Sheet.TxDetail(n.refId!!))
                            }
                        }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Dot(if (n.kind == NeedKind.LIMIT || n.kind == NeedKind.WRONG_ACCOUNT) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary)
                        HGap()
                        Column(Modifier.weight(1f)) {
                            Text(n.title, style = MaterialTheme.typography.bodyLarge)
                            Muted(n.sub)
                        }
                        if (n.kind == NeedKind.LIMIT) TextButton(onClick = { repo.launchUpdate { it.copy(dismissed = it.dismissed + n.key) } }) { Text("OK") }
                    }
                }
            }
        }
        item { Text("Your accounts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp)) }
        if (s.accounts.isEmpty()) item {
            SectionCard {
                Text("No accounts yet.")
                Muted("Add your bank accounts, cards and cash in Settings. Each one can have its own job and limit.")
                Gap()
                FilledTonalButton(onClick = { nav.push(Screen.AccountEdit(null)) }, shapes = ButtonDefaults.shapes()) { Text("Add an account") }
            }
        }
        items(s.accounts.sortedBy { it.order }, key = { it.id }) { a ->
            AccountCard(repo, s, a, p.ym) { setSheet(Sheet.AccountDetail(a.id)) }
        }
    }
}

@Composable
private fun AccountCard(repo: Repo, s: Store, a: Account, ym: YearMonth, onClick: () -> Unit) {
    val l = repo.ledger
    val p = l.period(ym)
    Surface(onClick = onClick, shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(a.name, parseColor(a.color))
                HGap()
                Column(Modifier.weight(1f)) {
                    Text(a.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Muted(a.job.ifEmpty { typeLabel(a.type) })
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(Money.format(l.balance(s, a.id)), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Muted(updatedText(l.lastUpdated(s, a.id)))
                }
            }
            a.monthlyLimit?.takeIf { it > 0 }?.let { limit ->
                val used = l.spent(s, p, a.id)
                Gap(10.dp)
                ProgressLine(used.toFloat() / limit, over = used > limit)
                Gap(4.dp)
                Muted("${Money.short(used)} of ${Money.short(limit)} this month")
            }
        }
    }
}

// ---------------- Spending ----------------

@Composable
fun SpendingTab(repo: Repo, s: Store, ym: YearMonth, setSheet: (Sheet?) -> Unit, modifier: Modifier) {
    val l = repo.ledger
    val p = l.period(ym)
    var cat by rememberSaveable { mutableStateOf<String?>(null) }
    var catPicked by rememberSaveable { mutableStateOf(false) }
    var acc by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    val byCat = l.byCategory(s, p)
    val total = l.spent(s, p)
    val max = byCat.maxOfOrNull { it.second } ?: 1
    val list = (if (query.isBlank()) l.spends(s, p) else s.txs.filter { it.kind == TxKind.SPEND })
        .filter { !catPicked || it.categoryId == cat }
        .filter { acc == null || it.accountId == acc }
        .filter { query.isBlank() || it.merchant.contains(query, true) || it.note.contains(query, true) }
        .sortedByDescending { it.time }

    LazyColumn(modifier.fillMaxWidth(), contentPadding = listPad, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.tertiaryContainer, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    Text("Spent in ${monthName(ym)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    Text(Money.format(total), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    Text("Moves between your own accounts are left out", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
                }
            }
        }
        if (byCat.isNotEmpty()) item {
            SectionCard(title = "By category · tap to filter") {
                byCat.forEach { (c, v) ->
                    val selected = catPicked && cat == c?.id
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest)
                            .clickable { if (selected) { catPicked = false; cat = null } else { catPicked = true; cat = c?.id } }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(c?.name ?: "No category", modifier = Modifier.width(96.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                        Box(Modifier.weight(1f).height(14.dp)) {
                            Box(Modifier.fillMaxHeight().fillMaxWidth(v.toFloat() / max).clip(RoundedCornerShape(7.dp)).background(parseColor(c?.color ?: "#8C8577")))
                        }
                        HGap(8.dp)
                        Text(Money.short(v), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, null) }, placeholder = { Text("Search shops and notes, all months") },
                shape = RoundedCornerShape(28.dp),
            )
        }
        if (s.accounts.size > 1) item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { FilterChip(selected = acc == null, onClick = { acc = null }, label = { Text("All accounts") }) }
                    items(s.accounts.sortedBy { it.order }) { a -> FilterChip(selected = acc == a.id, onClick = { acc = a.id }, label = { Text(a.name) }) }
                }
            }
        }
        item {
            Text(
                when {
                    query.isNotBlank() -> "${list.size} found"
                    catPicked -> (s.categories.firstOrNull { it.id == cat }?.name ?: "No category") + " in ${monthName(ym)}"
                    else -> "Latest"
                },
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
            )
        }
        if (list.isEmpty()) item { Muted("Nothing here yet. Spending shows up when a bank alert is read, or when you add it.") }
        items(list, key = { it.id }) { t -> TxRow(s, t) { setSheet(Sheet.TxDetail(t.id)) } }
    }
}

@Composable
fun TxRow(s: Store, t: Tx, onClick: () -> Unit) {
    val cat = s.categories.firstOrNull { it.id == t.categoryId }
    val color = parseColor(cat?.color ?: s.accounts.firstOrNull { it.id == t.accountId }?.color ?: "#8C8577")
    Surface(onClick = onClick, shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(t.merchant.ifEmpty { cat?.name ?: "?" }, color)
            HGap()
            Column(Modifier.weight(1f)) {
                Text(txTitle(s, t), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Muted(listOfNotNull(cat?.name.takeIf { t.kind == TxKind.SPEND }, txAccounts(s, t), whenText(t.time)).joinToString(" · "))
            }
            Column(horizontalAlignment = Alignment.End) {
                val sign = when (t.kind) {
                    TxKind.SPEND -> "−"
                    TxKind.INCOME -> "+"
                    else -> ""
                }
                Text(sign + Money.format(kotlin.math.abs(t.amount)), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                if (t.checkAmount) Text("Check amount", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                else if (t.repeatId != null) Muted("Repeat")
            }
        }
    }
}

fun txTitle(s: Store, t: Tx): String = when (t.kind) {
    TxKind.TRANSFER -> t.merchant.ifEmpty { "Transfer" }
    TxKind.UNTRACKED -> "Untracked"
    TxKind.OPENING -> "Starting balance"
    TxKind.INCOME -> t.merchant.ifEmpty { "Money in" }
    TxKind.SPEND -> t.merchant.ifEmpty { "Spending" }
}

fun txAccounts(s: Store, t: Tx): String = when (t.kind) {
    TxKind.TRANSFER -> "${t.accountId?.let { accountName(s, it) } ?: "?"} → ${t.toAccountId?.let { accountName(s, it) } ?: "?"}"
    else -> accountName(s, t.accountId)
}

// ---------------- Flows ----------------

@Composable
fun FlowsTab(repo: Repo, s: Store, ym: YearMonth, setSheet: (Sheet?) -> Unit, toast: (String) -> Unit, modifier: Modifier) {
    val l = repo.ledger
    val p = l.period(ym)
    val plan = l.planStatus(s, ym)
    val now = System.currentTimeMillis()
    val inMonth = s.txs.filter { it.time >= p.start && it.time < p.end }
    val moves = inMonth.filter { it.kind == TxKind.TRANSFER || it.kind == TxKind.INCOME }.sortedByDescending { it.time }

    LazyColumn(modifier.fillMaxWidth(), contentPadding = listPad, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            SectionCard(title = "Planned for ${monthName(ym)}", trailing = { Muted("${plan.count { it.done }} of ${plan.size} done") }) {
                if (plan.isEmpty()) Muted("No monthly plan yet. Add your salary and usual moves in Settings > Monthly plan.")
                plan.forEachIndexed { i, ps ->
                    if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    val m = ps.move
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${m.fromId?.let { accountName(s, it) } ?: m.label.ifEmpty { "Salary" }} → ${accountName(s, m.toId)}", style = MaterialTheme.typography.bodyLarge)
                            Muted(if (ps.done) "Done" else "Around the ${ordinal(m.day)}")
                        }
                        Text(Money.short(m.amount), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        HGap(8.dp)
                        if (ps.done) Icon(Icons.Filled.Check, "Done", tint = MaterialTheme.colorScheme.primary)
                        else FilledTonalButton(onClick = {
                            val time = if (ym == YearMonth.now()) now else p.start + (m.day.coerceAtMost(ym.lengthOfMonth()) - 1) * 86_400_000L + 43_200_000L
                            repo.launchUpdate { st -> l.tick(st, m, time, Repo.newId()) }
                            toast("Ticked")
                        }, shapes = ButtonDefaults.shapes()) { Text("Tick") }
                    }
                }
            }
        }
        item { FlowChart(repo, s, ym) }
        if (s.goals.isNotEmpty()) item {
            SectionCard(title = "Goals and caps") {
                s.goals.forEach { g ->
                    val got = l.goalProgress(s, g, if (ym == YearMonth.now()) now else p.end - 1)
                    Text(g.name, style = MaterialTheme.typography.bodyLarge)
                    Gap(4.dp)
                    ProgressLine(got.toFloat() / g.amount.coerceAtLeast(1), over = got > g.amount)
                    Gap(4.dp)
                    Muted("${Money.short(got)} of ${Money.short(g.amount)} ${if (g.kind == com.thangkieu.purrse.core.GoalKind.YEARLY_CAP) "this year" else "this month"}" +
                        if (g.kind == com.thangkieu.purrse.core.GoalKind.YEARLY_CAP && got < g.amount) " · ${Money.short(g.amount - got)} left" else "")
                    Gap()
                }
            }
        }
        item { Text("Money in and moves", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
        if (moves.isEmpty()) item { Muted("No money in or moves in ${monthName(ym)} yet.") }
        items(moves, key = { it.id }) { t -> TxRow(s, t) { setSheet(Sheet.TxDetail(t.id)) } }
    }
}

/** Where money came from and went this month, as bars: money in, each move, and spending from each account. */
@Composable
private fun FlowChart(repo: Repo, s: Store, ym: YearMonth) {
    val l = repo.ledger
    val p = l.period(ym)
    val inMonth = s.txs.filter { it.time >= p.start && it.time < p.end }
    data class Flow(val from: String, val to: String, val amount: Long, val color: androidx.compose.ui.graphics.Color)
    val primary = MaterialTheme.colorScheme.primary
    val coral = MaterialTheme.colorScheme.tertiary
    val flows = buildList {
        inMonth.filter { it.kind == TxKind.INCOME }.groupBy { it.accountId }.forEach { (acc, l2) ->
            add(Flow("Money in", accountName(s, acc), l2.sumOf { it.amount }, primary))
        }
        inMonth.filter { it.kind == TxKind.TRANSFER }.groupBy { it.accountId to it.toAccountId }.forEach { (k, l2) ->
            val color = s.accounts.firstOrNull { it.id == k.second }?.color?.let(::parseColor) ?: primary
            add(Flow(k.first?.let { accountName(s, it) } ?: "?", k.second?.let { accountName(s, it) } ?: "?", l2.sumOf { it.amount }, color))
        }
        inMonth.filter { it.kind == TxKind.SPEND }.groupBy { it.accountId }.forEach { (acc, l2) ->
            add(Flow(accountName(s, acc), "Spending", l2.sumOf { it.amount }, coral))
        }
    }.sortedByDescending { it.amount }
    val max = flows.maxOfOrNull { it.amount } ?: 1
    SectionCard(title = "Money moved in ${monthName(ym)}", trailing = { Text(Money.short(inMonth.filter { it.kind == TxKind.TRANSFER }.sumOf { it.amount }), fontWeight = FontWeight.SemiBold) }) {
        if (flows.isEmpty()) Muted("The flow fills in as money comes in, moves and gets spent.")
        flows.forEach { f ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${f.from} → ${f.to}", modifier = Modifier.width(150.dp), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Box(Modifier.weight(1f).height(16.dp)) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth((f.amount.toFloat() / max).coerceAtLeast(0.03f)).clip(RoundedCornerShape(8.dp)).background(f.color))
                }
                HGap(8.dp)
                Text(Money.short(f.amount), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

fun ordinal(d: Int): String = d.toString() + when {
    d in 11..13 -> "th"
    d % 10 == 1 -> "st"
    d % 10 == 2 -> "nd"
    d % 10 == 3 -> "rd"
    else -> "th"
}
