@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.thangkieu.purrse.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.drawText
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.thangkieu.purrse.core.Account
import com.thangkieu.purrse.core.AccountType
import com.thangkieu.purrse.core.Frequency
import com.thangkieu.purrse.core.GoalKind
import com.thangkieu.purrse.core.Money
import com.thangkieu.purrse.core.NeedKind
import com.thangkieu.purrse.core.Store
import com.thangkieu.purrse.core.Tx
import com.thangkieu.purrse.core.TxKind
import com.thangkieu.purrse.data.Repo
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2

private val listPad = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp)

fun monthName(ym: YearMonth): String = ym.format(DateTimeFormatter.ofPattern("MMMM", Locale.ENGLISH))

fun accountName(s: Store, id: String?): String = s.accounts.firstOrNull { it.id == id }?.name ?: "No account"

fun typeLabel(t: AccountType) = when (t) {
    AccountType.BANK -> "Bank"
    AccountType.CARD -> "Credit card"
    AccountType.CASH -> "Cash"
    AccountType.INVEST -> "Investing"
}

fun accountPicks(s: Store): List<Pick<String>> = s.accounts.sortedBy { it.order }.map { Pick(it.id, it.name, it.icon, it.color, it.job.ifEmpty { typeLabel(it.type) }) }
fun categoryPicks(s: Store): List<Pick<String>> = s.categories.sortedBy { it.order }.map { Pick(it.id, it.name, it.icon, it.color) }

// ---------------- Accounts ----------------

@Composable
fun AccountsTab(repo: Repo, s: Store, ym: YearMonth, nav: Nav, setSheet: (Sheet?) -> Unit, modifier: Modifier) {
    val l = repo.ledger
    val now = System.currentTimeMillis()
    val needs = l.needsYou(s, now)
    var arranging by rememberSaveable { mutableStateOf(false) }
    LazyColumn(modifier.fillMaxWidth(), contentPadding = listPad, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "glance") { MonthGlance(repo, s, ym, Modifier.animateItem()) }
        item(key = "needs") {
            AnimatedVisibility(needs.isNotEmpty()) {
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
        }
        item(key = "head") {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Your accounts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (s.accounts.size > 1) {
                    if (arranging) FilledTonalButton(onClick = { arranging = false }, shapes = ButtonDefaults.shapes()) { Text("Done") }
                    else IconButton(onClick = { arranging = true }) { Icon(Icons.Filled.Menu, "Arrange accounts") }
                }
            }
        }
        if (s.accounts.isEmpty()) item(key = "empty") {
            SectionCard {
                Text("No accounts yet.")
                Muted("Add your bank accounts, cards and cash in Settings. Each one can have its own job and limit.")
                Gap()
                FilledTonalButton(onClick = { nav.push(Screen.AccountEdit(null)) }, shapes = ButtonDefaults.shapes()) { Text("Add an account") }
            }
        }
        if (arranging) item(key = "arrange") { ArrangeAccounts(repo, s, ym) }
        else items(s.accounts.sortedBy { it.order }, key = { it.id }) { a ->
            Box(Modifier.animateItem()) { AccountCard(repo, s, a, ym, null) { setSheet(Sheet.AccountDetail(a.id)) } }
        }
    }
}

/** Drag accounts by their handle to put them in the order you want. */
@Composable
private fun ArrangeAccounts(repo: Repo, s: Store, ym: YearMonth) {
    var order by remember(s.accounts.map { it.id to it.order }) { mutableStateOf(s.accounts.sortedBy { it.order }.map { it.id }) }
    var dragging by remember { mutableStateOf<String?>(null) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val heights = remember { mutableStateMapOf<String, Int>() }
    val gap = with(androidx.compose.ui.platform.LocalDensity.current) { 12.dp.toPx() }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Muted("Drag the handle to move an account. The order is saved when you let go.")
        // key() keeps each card's drag going while the cards swap places under it.
        // No return inside key(): it is inline, and a return there breaks the release build.
        order.mapNotNull { id -> s.accounts.firstOrNull { it.id == id } }.forEach { a -> key(a.id) {
            val id = a.id
            val lifted = dragging == id
            Box(
                Modifier.onSizeChanged { heights[id] = it.height }.zIndex(if (lifted) 1f else 0f)
                    .graphicsLayer { translationY = if (lifted) dragY else 0f; scaleX = if (lifted) 1.02f else 1f; scaleY = if (lifted) 1.02f else 1f }
                    .then(if (lifted) Modifier.shadow(10.dp, RoundedCornerShape(24.dp)) else Modifier),
            ) {
                AccountCard(repo, s, a, ym, handle = Modifier.pointerInput(id) {
                    detectDragGestures(
                        onDragStart = { dragging = id; dragY = 0f },
                        onDragEnd = {
                            dragging = null; dragY = 0f
                            val ids = order
                            repo.launchUpdate { st -> st.copy(accounts = st.accounts.map { acc -> acc.copy(order = ids.indexOf(acc.id).takeIf { it >= 0 } ?: acc.order) }) }
                        },
                        onDragCancel = { dragging = null; dragY = 0f },
                    ) { change, d ->
                        change.consume()
                        dragY += d.y
                        val idx = order.indexOf(id)
                        if (dragY > 0 && idx < order.lastIndex) {
                            val next = (heights[order[idx + 1]] ?: 0) + gap
                            if (dragY > next / 2) { order = order.toMutableList().apply { add(idx + 1, removeAt(idx)) }; dragY -= next }
                        } else if (dragY < 0 && idx > 0) {
                            val prev = (heights[order[idx - 1]] ?: 0) + gap
                            if (-dragY > prev / 2) { order = order.toMutableList().apply { add(idx - 1, removeAt(idx)) }; dragY += prev }
                        }
                    }
                }) {}
            }
        } }
    }
}

@Composable
private fun AccountCard(repo: Repo, s: Store, a: Account, ym: YearMonth, handle: Modifier?, onClick: () -> Unit) {
    val l = repo.ledger
    val p = l.period(ym)
    Surface(onClick = onClick, enabled = handle == null, shape = RoundedCornerShape(24.dp), color = cardColor(), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp).animateContentSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (handle != null) {
                    Box(handle.size(40.dp), contentAlignment = Alignment.Center) { Icon(Icons.Filled.Menu, "Drag to move ${a.name}", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                    HGap(4.dp)
                }
                ItemIcon(a.icon, a.name, parseColor(a.color))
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
            a.monthlyLimit?.takeIf { it > 0 && handle == null }?.let { limit ->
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
    var kind by rememberSaveable { mutableStateOf("all") }
    val byCat = l.byCategory(s, p)
    val list = s.txs.filter { it.time >= p.start && it.time < p.end && it.kind != TxKind.OPENING }
        .filter {
            when {
                catPicked -> it.kind == TxKind.SPEND && it.categoryId == cat
                kind == "spend" -> it.kind == TxKind.SPEND
                kind == "in" -> it.kind == TxKind.INCOME
                kind == "move" -> it.kind == TxKind.TRANSFER
                else -> true
            }
        }
        .filter { acc == null || it.accountId == acc }
        .sortedByDescending { it.time }
    val pick: (String?) -> Unit = { id -> if (catPicked && cat == id) { catPicked = false; cat = null } else { catPicked = true; cat = id } }

    LazyColumn(modifier.fillMaxWidth(), contentPadding = listPad, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (byCat.isNotEmpty()) item(key = "pie") {
            SectionCard(title = "By category", trailing = { Muted("Tap to filter") }) {
                Pie(byCat.map { (c, v) -> Triple(c?.id, parseColor(c?.color ?: "#8C8577"), v) }, if (catPicked) cat else null, catPicked, pick)
                Gap()
                val total = byCat.sumOf { it.second }.coerceAtLeast(1)
                byCat.forEach { (c, v) ->
                    val selected = catPicked && cat == c?.id
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                            .clickable { pick(c?.id) }.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ItemIcon(c?.icon, c?.name ?: "?", parseColor(c?.color ?: "#8C8577"), 28.dp)
                        HGap(10.dp)
                        Text(c?.name ?: "No category", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Muted("${v * 100 / total}%")
                        HGap(10.dp)
                        Text(Money.short(v), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        item(key = "kinds") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("all" to "All", "spend" to "Spending", "in" to "Money in", "move" to "Moves")) { (k, name) ->
                    FilterChip(selected = kind == k && !catPicked, onClick = { kind = k; catPicked = false; cat = null }, label = { Text(name) })
                }
            }
        }
        if (s.accounts.size > 1) item(key = "accs") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(selected = acc == null, onClick = { acc = null }, label = { Text("All accounts") }) }
                items(s.accounts.sortedBy { it.order }) { a -> FilterChip(selected = acc == a.id, onClick = { acc = a.id }, label = { Text(a.name) }) }
            }
        }
        item(key = "title") {
            Text(
                if (catPicked) (s.categories.firstOrNull { it.id == cat }?.name ?: "No category") + " in ${monthName(ym)}" else "${list.size} in ${monthName(ym)}",
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
            )
        }
        if (list.isEmpty()) item(key = "none") { Muted("Nothing here yet. Transactions show up when a bank alert is read, or when you add one.") }
        items(list, key = { it.id }) { t -> Box(Modifier.animateItem()) { TxRow(s, t) { setSheet(Sheet.TxDetail(t.id)) } } }
    }
}

/** A donut of the month's spending that draws itself in. Tap a slice to filter by it. */
@Composable
private fun Pie(slices: List<Triple<String?, Color, Long>>, selected: String?, picked: Boolean, onPick: (String?) -> Unit) {
    val total = slices.sumOf { it.third }.toFloat().coerceAtLeast(1f)
    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, tween(700)) }
    val track = MaterialTheme.colorScheme.surfaceContainer
    Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
        Canvas(
            Modifier.size(200.dp).pointerInput(slices) {
                detectTapGestures { pos ->
                    val c = Offset(size.width / 2f, size.height / 2f)
                    var deg = (atan2(pos.y - c.y, pos.x - c.x) * 180 / PI).toFloat() + 90f
                    if (deg < 0) deg += 360f
                    var start = 0f
                    for ((id, _, v) in slices) {
                        val sweep = v / total * 360f
                        if (deg >= start && deg < start + sweep) { onPick(id); return@detectTapGestures }
                        start += sweep
                    }
                }
            },
        ) {
            val stroke = 34.dp.toPx()
            val inset = stroke / 2 + 8.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            var start = -90f
            for ((id, color, v) in slices) {
                val sweep = v / total * 360f * grow.value
                val dim = picked && id != selected
                drawArc(color.copy(alpha = if (dim) 0.3f else 1f), start, (sweep - 1.5f).coerceAtLeast(0.5f), false, Offset(inset, inset), arcSize, style = Stroke(if (picked && id == selected) stroke * 1.15f else stroke))
                start += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Muted(if (picked) "This category" else "Total")
            Text(Money.short(if (picked) slices.filter { it.first == selected }.sumOf { it.third } else total.toLong()), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun TxRow(s: Store, t: Tx, onClick: () -> Unit) {
    val cat = s.categories.firstOrNull { it.id == t.categoryId }
    Surface(onClick = onClick, shape = RoundedCornerShape(20.dp), color = cardColor(), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (t.kind == TxKind.SPEND && cat != null) ItemIcon(cat.icon, cat.name, parseColor(cat.color))
            else {
                val acc = s.accounts.firstOrNull { it.id == (if (t.kind == TxKind.TRANSFER) t.toAccountId ?: t.accountId else t.accountId) }
                if (acc != null) ItemIcon(acc.icon, acc.name, parseColor(acc.color)) else Avatar(t.merchant.ifEmpty { "?" }, parseColor("#8C8577"))
            }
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
                Text(sign + Money.format(kotlin.math.abs(t.amount)), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = amountColor(t))
                if (t.checkAmount) Text("Check amount", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                else if (t.repeatId != null) Muted("Recurring")
            }
        }
    }
}

/** Red for money going out, green for money coming in, plain for moves between your accounts. */
@Composable
fun amountColor(t: Tx): Color {
    val m = LocalMoneyColors.current
    return when (t.kind) {
        TxKind.SPEND -> m.out
        TxKind.INCOME -> m.into
        TxKind.UNTRACKED, TxKind.OPENING -> if (t.amount < 0) m.out else m.into
        TxKind.TRANSFER -> MaterialTheme.colorScheme.onSurface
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

// ---------------- Search ----------------

/** Search every month's shops and notes, with account and category filters. */
@Composable
fun SearchScreen(s: Store, nav: Nav, openTx: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var acc by rememberSaveable { mutableStateOf<String?>(null) }
    var cat by rememberSaveable { mutableStateOf<String?>(null) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val found = s.txs.filter { query.isNotBlank() || acc != null || cat != null }
        .filter { query.isBlank() || it.merchant.contains(query, true) || it.note.contains(query, true) }
        .filter { acc == null || it.accountId == acc || it.toAccountId == acc }
        .filter { cat == null || it.categoryId == cat }
        .sortedByDescending { it.time }
    Scaffold(topBar = {
        TopAppBar(
            title = {
                OutlinedTextField(
                    query, { query = it }, Modifier.fillMaxWidth().focusRequester(focus), singleLine = true, shape = RoundedCornerShape(28.dp),
                    placeholder = { Text("Search shops and notes") },
                    trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, "Clear") } },
                )
            },
            navigationIcon = { IconButton(onClick = nav.back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
        )
    }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) { PickField("Account", listOf(Pick<String?>(null, "All accounts")) + accountPicks(s).map { Pick<String?>(it.value, it.label, it.icon, it.color) }, acc, { acc = it }) }
                    Box(Modifier.weight(1f)) { PickField("Category", listOf(Pick<String?>(null, "All categories")) + categoryPicks(s).map { Pick<String?>(it.value, it.label, it.icon, it.color) }, cat, { cat = it }) }
                }
            }
            if (found.isNotEmpty()) item { Muted("${found.size} found · ${Money.format(found.filter { it.kind == TxKind.SPEND }.sumOf { it.amount })} spent") }
            else if (query.isNotBlank()) item { Muted("Nothing matches.") }
            items(found, key = { it.id }) { t -> Box(Modifier.animateItem()) { TxRow(s, t) { openTx(t.id) } } }
        }
    }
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
    val recurring = s.repeats.filter { r -> r.frequency == Frequency.MONTHLY || r.month == ym.monthValue }.sortedBy { it.day }

    LazyColumn(modifier.fillMaxWidth(), contentPadding = listPad, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "plan") {
            SectionCard(title = "Planned for ${monthName(ym)}", trailing = { Muted("${plan.count { it.done }} of ${plan.size} done") }) {
                if (plan.isEmpty()) Muted("No monthly plan yet. Add your salary and usual moves in Settings > Monthly plan.")
                plan.forEachIndexed { i, ps ->
                    if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    val m = ps.move
                    val tx = ps.txId?.let { id -> s.txs.firstOrNull { it.id == id } }
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = ps.done, onCheckedChange = { on ->
                            if (on) {
                                val time = if (ym == YearMonth.now()) now else p.start + (m.day.coerceAtMost(ym.lengthOfMonth()) - 1) * 86_400_000L + 43_200_000L
                                repo.launchUpdate { st -> l.tick(st, m, time, Repo.newId()) }
                                toast("Ticked")
                            } else if (ps.txId != null) {
                                repo.launchUpdate { st -> l.untick(st, ps.txId) }
                                toast("Unticked")
                            }
                        })
                        Column(Modifier.weight(1f)) {
                            Text("${m.fromId?.let { accountName(s, it) } ?: m.label.ifEmpty { "Salary" }} → ${accountName(s, m.toId)}", style = MaterialTheme.typography.bodyLarge)
                            Muted(
                                when {
                                    !ps.done -> "Around the ${ordinal(m.day)}"
                                    tx?.source?.startsWith("Ticked by hand") == true -> "Ticked by you"
                                    else -> "Matched an alert"
                                },
                            )
                        }
                        Text(Money.short(m.amount), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        item(key = "chart") { FlowChart(repo, s, ym) }

        if (recurring.isNotEmpty()) item(key = "recurring") {
            SectionCard(title = "Recurring in ${monthName(ym)}", trailing = { Muted(Money.short(recurring.sumOf { it.amount })) }) {
                recurring.forEach { r ->
                    val cat = s.categories.firstOrNull { it.id == r.categoryId }
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        ItemIcon(cat?.icon, r.name, parseColor(cat?.color ?: "#7A7468"), 32.dp)
                        HGap()
                        Column(Modifier.weight(1f)) {
                            Text(r.name)
                            Muted("${repo.ledger.dueDate(r, ym.atDay(1)).dayOfMonth} ${ym.format(DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH))}" + if (r.amountCanChange) " · amount can change" else "")
                        }
                        Text(Money.format(r.amount), fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        if (s.goals.isNotEmpty()) item(key = "goals") {
            SectionCard(title = "Goals and caps") {
                s.goals.forEach { g ->
                    val got = l.goalProgress(s, g, if (ym == YearMonth.now()) now else p.end - 1)
                    Text(g.name, style = MaterialTheme.typography.bodyLarge)
                    Gap(4.dp)
                    ProgressLine(got.toFloat() / g.amount.coerceAtLeast(1), over = got > g.amount)
                    Gap(4.dp)
                    Muted("${Money.short(got)} of ${Money.short(g.amount)} ${if (g.kind == GoalKind.YEARLY_CAP) "this year" else "this month"}" +
                        if (g.kind == GoalKind.YEARLY_CAP && got < g.amount) " · ${Money.short(g.amount - got)} left" else "")
                    Gap()
                }
            }
        }
        item(key = "movesTitle") { Text("Money in and moves", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
        if (moves.isEmpty()) item(key = "noMoves") { Muted("No money in or moves in ${monthName(ym)} yet.") }
        items(moves, key = { it.id }) { t -> Box(Modifier.animateItem()) { TxRow(s, t) { setSheet(Sheet.TxDetail(t.id)) } } }
    }
}

/**
 * Where the month's money came from and went, as a flow chart like the prototype: money in on the left, each
 * account it passed through, and spending. Each band's width is its amount. It draws itself in from the left.
 */
@Composable
private fun FlowChart(repo: Repo, s: Store, ym: YearMonth) {
    val links = repo.ledger.flowLinks(s, ym)
    val moved = links.filter { it.from.startsWith("acc:") && it.to.startsWith("acc:") }.sumOf { it.amount }
    val grow = remember(ym) { Animatable(0f) }
    LaunchedEffect(ym) { grow.animateTo(1f, tween(900)) }
    val spendColor = LocalMoneyColors.current.out
    val inColor = MaterialTheme.colorScheme.primary
    SectionCard(title = "Money moved in ${monthName(ym)}", trailing = { Text(Money.short(moved), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }) {
        if (links.isEmpty()) { Muted("The chart fills in as money comes in, moves between your accounts and gets spent."); return@SectionCard }
        val layout = remember(links) { sankeyLayout(links) }
        fun nameOf(id: String) = when {
            id == "spend" -> "Spending"
            id.startsWith("in:") -> id.removePrefix("in:")
            else -> accountName(s, id.removePrefix("acc:"))
        }
        fun colorOf(id: String) = when {
            id == "spend" -> spendColor
            id.startsWith("in:") -> inColor
            else -> parseColor(s.accounts.firstOrNull { it.id == id.removePrefix("acc:") }?.color ?: "#7A7468")
        }
        val measurer = androidx.compose.ui.text.rememberTextMeasurer()
        val nameStyle = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
        val valueStyle = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        val height = (180 + 28 * (layout.maxStack - 1).coerceAtLeast(0)).coerceAtMost(340).dp
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val nodeW = 10.dp.toPx()
            val gap = 14.dp.toPx()
            val labelRoom = 86.dp.toPx()
            val cols = layout.columns.size
            val colStep = if (cols > 1) (size.width - nodeW - labelRoom) / (cols - 1) else 0f
            // One scale for every column, so a band keeps its width from start to end.
            val scale = layout.columns.minOf { col -> (size.height - gap * (col.size - 1)) / col.sumOf { layout.value[it]!! }.toFloat() }
            val top = mutableMapOf<String, Float>()
            val x = mutableMapOf<String, Float>()
            layout.columns.forEachIndexed { ci, col ->
                var y = 0f
                col.forEach { id -> top[id] = y; x[id] = ci * colStep; y += layout.value[id]!! * scale + gap }
            }
            val outY = top.toMutableMap()
            val inY = top.toMutableMap()
            clipRect(right = size.width * grow.value) {
                // Bands first, so the nodes and words sit on top.
                layout.links.sortedBy { top[it.to] }.sortedBy { top[it.from] }.forEach { lk ->
                    val h = lk.amount * scale
                    val x0 = x[lk.from]!! + nodeW
                    val x1 = x[lk.to]!!
                    val y0 = outY[lk.from]!!; outY[lk.from] = y0 + h
                    val y1 = inY[lk.to]!!; inY[lk.to] = y1 + h
                    val mid = (x0 + x1) / 2
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(x0, y0)
                        cubicTo(mid, y0, mid, y1, x1, y1)
                        lineTo(x1, y1 + h)
                        cubicTo(mid, y1 + h, mid, y0 + h, x0, y0 + h)
                        close()
                    }
                    drawPath(path, colorOf(lk.to).copy(alpha = 0.22f))
                }
                layout.columns.flatten().forEach { id ->
                    val h = (layout.value[id]!! * scale).coerceAtLeast(2f)
                    drawRoundRect(colorOf(id), Offset(x[id]!!, top[id]!!), Size(nodeW, h), androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
                    val name = measurer.measure(nameOf(id), nameStyle, maxLines = 1, overflow = TextOverflow.Ellipsis, constraints = androidx.compose.ui.unit.Constraints(maxWidth = labelRoom.toInt()))
                    val value = measurer.measure(Money.short(layout.value[id]!!), valueStyle, maxLines = 1)
                    val lx = x[id]!! + nodeW + 6.dp.toPx()
                    val ly = top[id]!! + (h - name.size.height - value.size.height) / 2
                    drawText(name, topLeft = Offset(lx, ly.coerceIn(0f, size.height - name.size.height - value.size.height)))
                    drawText(value, topLeft = Offset(lx, (ly + name.size.height).coerceIn(name.size.height.toFloat(), size.height - value.size.height)))
                }
            }
        }
    }
}

private class Sankey(val columns: List<List<String>>, val value: Map<String, Long>, val links: List<com.thangkieu.purrse.core.FlowLink>) {
    val maxStack get() = columns.maxOf { it.size }
}

/** Puts each node in a column: money in first, then each account one step after what feeds it, spending last. */
private fun sankeyLayout(links: List<com.thangkieu.purrse.core.FlowLink>): Sankey {
    val nodes = (links.map { it.from } + links.map { it.to }).distinct()
    val col = nodes.associateWith { if (it.startsWith("in:")) 0 else 1 }.toMutableMap()
    // Longest path from the left, with a cap so a loop between two accounts can't run forever.
    repeat(nodes.size) {
        links.filter { it.to != "spend" }.forEach { lk -> if (col[lk.to]!! < col[lk.from]!! + 1) col[lk.to] = (col[lk.from]!! + 1).coerceAtMost(nodes.size) }
    }
    if ("spend" in col) col["spend"] = (links.filter { it.to == "spend" }.maxOf { col[it.from]!! } + 1)
    // Squash empty columns.
    val used = col.values.distinct().sorted()
    val value = nodes.associateWith { id -> maxOf(links.filter { it.to == id }.sumOf { it.amount }, links.filter { it.from == id }.sumOf { it.amount }) }
    val columns = used.map { c -> col.filterValues { it == c }.keys.sortedByDescending { value[it] } }
    return Sankey(columns, value, links)
}

/** The month at a glance: what came in, what went out, and how this month's spending compares by the same day. */
@Composable
private fun MonthGlance(repo: Repo, s: Store, ym: YearMonth, modifier: Modifier) {
    val l = repo.ledger
    val p = l.period(ym)
    val inMonth = s.txs.filter { it.time >= p.start && it.time < p.end }
    val moneyIn = inMonth.filter { it.kind == TxKind.INCOME }.sumOf { it.amount }
    val spent = l.spent(s, p)
    val money = LocalMoneyColors.current
    val today = java.time.LocalDate.now()
    val day = if (ym == YearMonth.from(today)) today.dayOfMonth else ym.lengthOfMonth()
    val before = l.spentByDay(s, ym.minusMonths(1), day)
    val top = l.byCategory(s, p).firstOrNull()
    SectionCard(modifier) {
        Row(Modifier.fillMaxWidth()) {
            Stat("Money in", Money.short(moneyIn), money.into, Modifier.weight(1f))
            Stat("Spent", Money.short(spent), money.out, Modifier.weight(1f))
            Stat("Left", Money.short(moneyIn - spent), if (moneyIn - spent < 0) money.out else MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
        }
        if (moneyIn > 0) {
            Gap(10.dp)
            ProgressLine(spent.toFloat() / moneyIn, over = spent > moneyIn)
            Gap(4.dp)
            Muted("${(spent * 100 / moneyIn)}% of the money in is spent")
        }
        Gap(10.dp)
        val diff = spent - before
        val last = monthName(ym.minusMonths(1))
        Text(
            when {
                before == 0L && spent == 0L -> "Nothing spent yet this month."
                before == 0L -> "Nothing was spent in $last by day $day."
                diff > 0 -> "${Money.short(diff)} more than by day $day of $last"
                diff < 0 -> "${Money.short(-diff)} less than by day $day of $last"
                else -> "Same as by day $day of $last"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = if (diff > 0 && before > 0) money.out else if (diff < 0) money.into else MaterialTheme.colorScheme.onSurface,
        )
        if (top != null && spent > 0) Muted("Most on ${top.first?.name ?: "no category"}: ${Money.short(top.second)}, ${top.second * 100 / spent}% of spending")
    }
}

@Composable
private fun Stat(label: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier) {
        Muted(label)
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = color, maxLines = 1)
    }
}

fun ordinal(d: Int): String = d.toString() + when {
    d in 11..13 -> "th"
    d % 10 == 1 -> "st"
    d % 10 == 2 -> "nd"
    d % 10 == 3 -> "rd"
    else -> "th"
}
