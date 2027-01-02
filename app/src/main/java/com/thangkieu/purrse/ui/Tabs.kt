@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.thangkieu.purrse.ui

import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import com.thangkieu.purrse.core.format
import com.thangkieu.purrse.core.short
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
        item(key = "glance") { MonthGlance(repo, s, ym, Modifier.animateItem()) { setSheet(Sheet.Compare(ym.toString())) } }
        item(key = "needs") {
            AnimatedVisibility(needs.isNotEmpty()) {
                SectionCard(title = "Needs you") {
                    needs.forEachIndexed { i, n ->
                        if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                when (n.kind) {
                                    NeedKind.INBOX -> nav.push(Screen.Inbox)
                                    NeedKind.LIMIT -> nav.push(Screen.AccountDetail(n.refId!!))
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
                    else IconButton(onClick = { arranging = true }) { Icon(SwapVertIcon, "Arrange accounts") }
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
            Box(Modifier.animateItem()) { AccountCard(repo, s, a, ym, null) { nav.push(Screen.AccountDetail(a.id)) } }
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
                    Box(handle.size(40.dp), contentAlignment = Alignment.Center) { Icon(LineIcons.Grip, "Drag to move ${a.name}", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                    HGap(4.dp)
                }
                ItemIcon(a.icon, a.name, parseColor(a.color))
                HGap()
                Column(Modifier.weight(1f)) {
                    Text(a.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Muted(a.job.ifEmpty { typeLabel(a.type) })
                }
                Column(horizontalAlignment = Alignment.End) {
                    val bal = l.balance(s, a.id)
                    val hide = s.settings.hideBalances
                    Text(if (hide) masked(a.currency) else Money.format(bal, a.currency), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    // Another currency shows about what it is in SGD; SGD accounts show when they last changed.
                    if (a.currency != com.thangkieu.purrse.core.Currencies.SGD && !hide) Muted(aboutSgd(s, bal, a.currency))
                    else Muted(updatedText(l.lastUpdated(s, a.id)))
                }
            }
            a.monthlyLimit?.takeIf { it > 0 && handle == null }?.let { limit ->
                val used = l.spent(s, p, a.id)
                Gap(10.dp)
                ProgressLine(used.toFloat() / limit, over = used > limit)
                Gap(4.dp)
                Muted("${Money.short(used, a.currency)} of ${Money.short(limit, a.currency)} this month")
            }
        }
    }
}

// ---------------- Spending ----------------

@Composable
fun SpendingTab(repo: Repo, s: Store, ym: YearMonth, nav: Nav, setSheet: (Sheet?) -> Unit, toast: (String) -> Unit, modifier: Modifier) {
    val l = repo.ledger
    val p = l.period(ym)
    var acc by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<Tx?>(null) }
    val byCat = l.byCategory(s, p)
    val list = s.txs.filter { it.time >= p.start && it.time < p.end && it.kind != TxKind.OPENING }
        .filter { acc == null || it.accountId == acc || it.toAccountId == acc }
        .sortedByDescending { it.time }
    val openCat: (String?) -> Unit = { id -> nav.push(Screen.CategoryTxs(id, ym.toString())) }

    LazyColumn(modifier.fillMaxWidth(), contentPadding = listPad, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (byCat.isNotEmpty()) item(key = "pie") {
            SectionCard(title = "By category", trailing = {
                TextButton(onClick = { nav.push(Screen.CategorySpend(ym.toString())) }, contentPadding = PaddingValues(start = 12.dp, end = 4.dp)) {
                    Text("See all", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(18.dp))
                }
            }) {
                // The pie with its legend beside it; the full list is behind See all.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(150.dp)) {
                        Pie(byCat.map { (c, v) -> Triple(c?.id, parseColor(c?.color ?: "#8C8577"), v) }, null, false, openCat)
                    }
                    HGap(14.dp)
                    val total = byCat.sumOf { it.second }.coerceAtLeast(1)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        byCat.take(5).forEach { (c, v) ->
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { openCat(c?.id) }.padding(vertical = 5.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Dot(parseColor(c?.color ?: "#8C8577"))
                                HGap(8.dp)
                                Text(c?.name ?: "No category", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${v * 100 / total}%", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            }
                        }
                        if (byCat.size > 5) Muted("and ${byCat.size - 5} more", Modifier.padding(start = 4.dp))
                    }
                }
            }
        }
        if (s.accounts.size > 1) item(key = "accs") {
            PickField(
                "Account",
                listOf(Pick<String?>(null, "All accounts")) + accountPicks(s).map { Pick<String?>(it.value, it.label, it.icon, it.color) },
                acc, { acc = it },
            )
        }
        item(key = "title") {
            Text("${list.size} in ${monthName(ym)}", style = MaterialTheme.typography.titleMedium)
        }
        if (list.isEmpty()) item(key = "none") { Muted("Nothing here yet. Transactions show up when a bank alert is read, or when you add one.") }
        // Grouped under a heading for each day, so each row needs no time line of its own.
        list.groupBy { java.time.Instant.ofEpochMilli(it.time).atZone(java.time.ZoneId.systemDefault()).toLocalDate() }.forEach { (day, txs) ->
            item(key = "day-$day") { Text(dayText(day), Modifier.animateItem().padding(top = 4.dp, start = 4.dp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            // Each day's rows share one white box, with a thin line between them.
            item(key = "box-$day") {
                Surface(Modifier.animateItem().fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = cardColor()) {
                    Column {
                        txs.forEachIndexed { i, t ->
                            key(t.id) {
                                if (i > 0) HorizontalDivider(Modifier.padding(start = 64.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                SwipeToDelete({ deleting = t }, RoundedCornerShape(0.dp)) { TxRow(s, t, viewing = acc, showTime = false, boxed = true) { setSheet(Sheet.TxDetail(t.id)) } }
                            }
                        }
                    }
                }
            }
        }
    }
    deleting?.let { t ->
        ConfirmDelete("Delete this transaction?", "${txTitle(s, t)}, ${Money.format(kotlin.math.abs(t.amount), l.currencyOf(s, t.accountId))}. Balances and spending update.", onYes = {
            repo.launchUpdate { st -> st.copy(txs = st.txs.filter { it.id != t.id }) }
            deleting = null
            toast("Deleted")
        }, onNo = { deleting = null })
    }
}

/** A donut of the month's spending that draws itself in. Tap a slice to filter by it. */
@Composable
private fun Pie(slices: List<Triple<String?, Color, Long>>, selected: String?, picked: Boolean, onPick: (String?) -> Unit) {
    val total = slices.sumOf { it.third }.toFloat().coerceAtLeast(1f)
    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, tween(700)) }
    val track = MaterialTheme.colorScheme.surfaceContainer
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(
            Modifier.fillMaxSize().pointerInput(slices) {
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
            val stroke = 26.dp.toPx()
            val inset = stroke / 2 + 4.dp.toPx()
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
        // The cover already shows the month's total, so the middle stays empty until a slice is tapped.
        if (picked) Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Muted("This category")
            Text(Money.short(slices.filter { it.first == selected }.sumOf { it.third }), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun TxRow(s: Store, t: Tx, viewing: String? = null, showTime: Boolean = true, boxed: Boolean = false, onClick: () -> Unit) {
    val cat = s.categories.firstOrNull { it.id == t.categoryId }
    // In a day's box the row is square, so the box's own rounded corners show.
    Surface(onClick = onClick, shape = if (boxed) androidx.compose.ui.graphics.RectangleShape else RoundedCornerShape(20.dp), color = cardColor(), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (t.kind == TxKind.SPEND && cat != null) ItemIcon(cat.icon, cat.name, parseColor(cat.color))
            else {
                val acc = s.accounts.firstOrNull { it.id == (if (t.kind == TxKind.TRANSFER) t.toAccountId ?: t.accountId else t.accountId) }
                if (acc != null) ItemIcon(acc.icon, acc.name, parseColor(acc.color)) else Avatar(t.merchant.ifEmpty { "?" }, parseColor("#8C8577"))
            }
            HGap()
            // Name, then category and account, then the time on its own last line unless a day heading shows it.
            Column(Modifier.weight(1f)) {
                Text(txTitle(s, t), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (t.kind == TxKind.TRANSFER) {
                    // A drawn arrow: the text arrow sits low in the phone's font.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Muted(t.accountId?.let { accountName(s, it) } ?: "?", Modifier.weight(1f, fill = false), maxLines = 1)
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, "to", Modifier.padding(horizontal = 4.dp).size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Muted(t.toAccountId?.let { accountName(s, it) } ?: "?", Modifier.weight(1f, fill = false), maxLines = 1)
                    }
                } else Muted(listOfNotNull(cat?.name.takeIf { t.kind == TxKind.SPEND }, txAccounts(s, t)).joinToString(" · "), maxLines = 1)
                if (showTime) Muted(whenText(t.time))
            }
            Column(horizontalAlignment = Alignment.End) {
                // No plus or minus: the colour says whether money came in or went out.
                // On the receiving account's own page, a move shows what arrived, in that account's currency.
                val arriving = viewing != null && t.kind == TxKind.TRANSFER && t.toAccountId == viewing
                val cur = s.accounts.firstOrNull { it.id == (if (arriving) t.toAccountId else t.accountId) }?.currency ?: com.thangkieu.purrse.core.Currencies.SGD
                Text(Money.format(kotlin.math.abs(if (arriving) t.toAmount ?: t.amount else t.amount), cur), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = amountColor(t, viewing))
                // A charge in another currency shows what the shop charged under it, "est." while worked out from the rate.
                if (t.chargedAmount != null && t.chargedCurrency != null) Muted(Money.format(t.chargedAmount, t.chargedCurrency) + if (t.estimated) " · est." else "")
                else if (t.checkAmount) Text("Check amount", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                else if (t.repeatId != null) Muted("Recurring")
            }
        }
    }
}

/** Red for money going out, green for money coming in, plain for moves between your accounts. */
@Composable
fun amountColor(t: Tx, viewing: String? = null): Color {
    val m = LocalMoneyColors.current
    return when (t.kind) {
        TxKind.SPEND -> m.out
        TxKind.INCOME -> m.into
        TxKind.UNTRACKED, TxKind.OPENING -> if (t.amount < 0) m.out else m.into
        // Seen from one account, a move is money out of it or into it. In the full list it's both, so it stays plain.
        TxKind.TRANSFER -> when (viewing) {
            null -> MaterialTheme.colorScheme.onSurface
            t.toAccountId -> m.into
            t.accountId -> m.out
            else -> MaterialTheme.colorScheme.onSurface
        }
    }
}

/** A day heading: Today, Yesterday, then "Sat, 27 Dec" (with the year when it isn't this year). */
fun dayText(day: java.time.LocalDate, today: java.time.LocalDate = java.time.LocalDate.now()): String = when (day) {
    today -> "Today"
    today.minusDays(1) -> "Yesterday"
    else -> day.format(java.time.format.DateTimeFormatter.ofPattern(if (day.year == today.year) "EEE, d MMM" else "EEE, d MMM yyyy", java.util.Locale.getDefault()))
}

fun txTitle(s: Store, t: Tx): String = when (t.kind) {
    TxKind.TRANSFER -> t.merchant.ifEmpty { "Transfer" }
    TxKind.UNTRACKED -> "Untracked"
    TxKind.OPENING -> "Starting balance"
    TxKind.INCOME -> t.merchant.ifEmpty { "Income" }
    TxKind.SPEND -> t.merchant.ifEmpty { "Expense" }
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
                // Same look as the app's other fields: white fill, grey outline, 16dp corners.
                OutlinedTextField(
                    query, { query = it }, Modifier.fillMaxWidth().padding(end = 12.dp).focusRequester(focus), singleLine = true, shape = FieldShape,
                    placeholder = { Text("Search shops and notes") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = fieldColor(), unfocusedContainerColor = fieldColor(),
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    ),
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
            if (found.isNotEmpty()) item { Muted("${found.size} found · ${Money.format(found.filter { it.kind == TxKind.SPEND }.sumOf { com.thangkieu.purrse.core.Ledger().sgd(s, it) })} spent") }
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
                        // The box lines up with the card's left edge, like the title; its tap area still reaches past it.
                        Box(Modifier.width(36.dp)) { RoundCheck(ps.done, modifier = Modifier.wrapContentWidth(Alignment.Start, unbounded = true).offset(x = (-13).dp), onChange = { on ->
                            if (on) {
                                val time = if (ym == YearMonth.now()) now else p.start + (m.day.coerceAtMost(ym.lengthOfMonth()) - 1) * 86_400_000L + 43_200_000L
                                repo.launchUpdate { st -> l.tick(st, m, time, Repo.newId()) }
                                toast("Ticked")
                            } else if (ps.txId != null) {
                                repo.launchUpdate { st -> l.untick(st, ps.txId) }
                                toast("Unticked")
                            }
                        }) }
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
                        Text(Money.format(r.amount, repo.ledger.currencyOf(s, r.accountId)), fontWeight = FontWeight.Medium)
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
/** One side of the account's Sankey: a name, an amount and a colour. */
private class FlowNode(val name: String, val amount: Long, val color: Color)

/**
 * The money flow chart on its own full screen page, drawn on a canvas about twice the screen's width so every name and
 * amount has room beside its bar. It opens at normal size from the left: drag to move, pinch in to zoom, and pinch out
 * until the whole chart fits the screen. Double-tap switches between the whole chart and normal size.
 */
@Composable
private fun FullFlow(account: String, month: String, currency: String, left: List<FlowNode>, right: List<FlowNode>, inSum: Long, midColor: Color, onClose: () -> Unit) {
    androidx.compose.ui.window.Dialog(onClose, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close") }
                    Column(Modifier.weight(1f)) {
                        Text("Where money goes", style = MaterialTheme.typography.titleMedium)
                        Muted("$account · $month")
                    }
                }
                androidx.compose.foundation.layout.BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                    val density = androidx.compose.ui.platform.LocalDensity.current
                    val viewW = constraints.maxWidth.toFloat()
                    val viewH = constraints.maxHeight.toFloat()
                    val canvasW = viewW * 2.2f
                    val fitZoom = viewW / canvasW
                    // Opens fitted: the whole chart in view, centred top to bottom.
                    var zoom by remember { mutableStateOf(fitZoom) }
                    var pan by remember { mutableStateOf(Offset(0f, (viewH - viewH * fitZoom) / 2)) }
                    var tapAt by remember { mutableStateOf<Offset?>(null) }
                    // Keeps the chart on screen: no dragging past its edges.
                    fun clamp(p: Offset, z: Float): Offset {
                        // Smaller than the view: keep it centred. Bigger: no dragging past its edges.
                        fun axis(v: Float, content: Float, view: Float) =
                            if (content <= view) (view - content) / 2 else v.coerceIn(view - content, 0f)
                        return Offset(axis(p.x, canvasW * z, viewW), axis(p.y, viewH * z, viewH))
                    }
                    Box(
                        Modifier.fillMaxSize()
                            .pointerInput(Unit) {
                                detectTransformGestures { centroid, p, z, _ ->
                                    val nz = (zoom * z).coerceIn(fitZoom, 4f)
                                    // Zoom around the fingers, then move by the drag.
                                    val np = centroid - (centroid - pan) * (nz / zoom) + p
                                    zoom = nz; pan = clamp(np, nz)
                                }
                            }
                            .pointerInput(Unit) {
                                detectTapGestures(onTap = { p ->
                                    // From the screen to the chart's own coordinates. Tapping the same row again closes its box.
                                    val c = (p - pan) / zoom
                                    val was = tapAt
                                    tapAt = if (was != null && (was - c).getDistance() < 24.dp.toPx()) null else c
                                }, onDoubleTap = {
                                    if (zoom > fitZoom + 0.01f) { zoom = fitZoom; pan = Offset(0f, (viewH - viewH * fitZoom) / 2) }
                                    else { zoom = 1f; pan = Offset.Zero }
                                })
                            },
                    ) {
                        WideFlow(
                            left, right, inSum, midColor, account, currency, tapAt,
                            // Wider than the screen, starting at its left edge.
                            Modifier.wrapContentSize(Alignment.TopStart, unbounded = true)
                                .size(with(density) { canvasW.toDp() }, with(density) { viewH.toDp() })
                                .graphicsLayer {
                                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                                    scaleX = zoom; scaleY = zoom; translationX = pan.x; translationY = pan.y
                                },
                        )
                    }
                }
                Muted("Tap a row for details. Pinch or double-tap to zoom in, then drag to move.", Modifier.align(Alignment.CenterHorizontally).padding(12.dp))
            }
        }
    }
}

/**
 * The wide chart: money in on the left with its labels to the left of the bars, the account in the middle with its
 * name above, and money out on the right with labels to the right. Every row gets at least room for its label, so
 * small amounts never overlap; bars stay to scale. [tapAt] is a tap in the chart's own coordinates: the row under it is
 * highlighted with a box giving where the money went, the amount and its share.
 */
@Composable
private fun WideFlow(left: List<FlowNode>, right: List<FlowNode>, inSum: Long, midColor: Color, account: String, currency: String, tapAt: Offset?, modifier: Modifier) {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val nameStyle = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurface)
    val valueStyle = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val midStyle = MaterialTheme.typography.titleSmall.copy(color = midColor)
    val tipTitle = MaterialTheme.typography.labelLarge.copy(color = Color.White)
    val tipValue = MaterialTheme.typography.titleMedium.copy(color = Color(0xFF7EE2B8))
    val tipNote = MaterialTheme.typography.labelMedium.copy(color = Color(0xFFB8BEC9))
    Canvas(modifier) {
        val barW = 10.dp.toPx()
        val gap = 14.dp.toPx()
        val slot = 48.dp.toPx()
        val top = 48.dp.toPx()
        val usable = size.height - top - 16.dp.toPx()
        val xL = size.width * 0.18f
        val xM = size.width * 0.5f
        val xR = size.width * 0.80f
        val outSum = right.sumOf { it.amount }
        val total = maxOf(inSum, outSum).coerceAtLeast(1).toFloat()
        val scale = usable / total
        fun rows(list: List<FlowNode>): List<Pair<Float, Float>> {
            if (list.isEmpty()) return emptyList()
            val room = usable - gap * (list.size - 1)
            val want = list.map { (it.amount / total * room).coerceAtLeast(slot) }
            val over = want.sum() - room
            val bigSum = want.filter { it > slot }.sum()
            val h = want.map { w -> if (over > 0 && w > slot && bigSum > 0) (w - over * w / bigSum).coerceAtLeast(slot) else w }
            var y = top
            return h.map { hh -> (y to hh).also { y += hh + gap } }
        }
        val lr = rows(left)
        val rr = rows(right)
        // Which row the tap is on: the left half of the chart belongs to money in, the right half to money out.
        val hitLeft = tapAt?.takeIf { it.x < xM }?.let { p -> lr.indexOfFirst { (y, h) -> p.y >= y - gap / 2 && p.y <= y + h + gap / 2 } }?.takeIf { it >= 0 }
        val hitRight = tapAt?.takeIf { it.x > xM + barW }?.let { p -> rr.indexOfFirst { (y, h) -> p.y >= y - gap / 2 && p.y <= y + h + gap / 2 } }?.takeIf { it >= 0 }
        val anyHit = hitLeft != null || hitRight != null
        fun band(x0: Float, y0: Float, h0: Float, x1: Float, y1: Float, h1: Float, c: Color, on: Boolean) {
            val mid = (x0 + x1) / 2
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(x0, y0); cubicTo(mid, y0, mid, y1, x1, y1); lineTo(x1, y1 + h1); cubicTo(mid, y1 + h1, mid, y0 + h0, x0, y0 + h0); close()
            }
            drawPath(path, c.copy(alpha = if (!anyHit) 0.35f else if (on) 0.6f else 0.12f))
        }
        fun label(name: String, value: String, x: Float, yMid: Float, alignEnd: Boolean, style: androidx.compose.ui.text.TextStyle = nameStyle) {
            val n = measurer.measure(name, style, maxLines = 1)
            val v = measurer.measure(value, valueStyle, maxLines = 1)
            val y = yMid - (n.size.height + v.size.height) / 2f
            drawText(n, topLeft = Offset(if (alignEnd) x - n.size.width else x, y))
            drawText(v, topLeft = Offset(if (alignEnd) x - v.size.width else x, y + n.size.height))
        }
        fun share(part: Long, of: Long) = if (of <= 0) "" else " (%.1f%%)".format(part * 100.0 / of)
        var tip: Triple<String, Long, String>? = null
        var tipAt = Offset.Zero
        var into = top
        left.forEachIndexed { i, n ->
            val (y, h) = lr[i]
            val bh = (n.amount * scale).coerceAtMost(h).coerceAtLeast(3f)
            val by = y + (h - bh) / 2
            band(xL + barW, by, bh, xM, into, n.amount * scale, n.color, hitLeft == i)
            drawRoundRect(n.color, Offset(xL, by), Size(barW, bh), androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()))
            label(n.name, Money.format(n.amount, currency) + share(n.amount, inSum), xL - 8.dp.toPx(), y + h / 2, alignEnd = true)
            if (hitLeft == i) { tip = Triple("${n.name} → $account", n.amount, share(n.amount, inSum).trim().removeSurrounding("(", ")") + " of money in"); tipAt = tapAt!! }
            into += n.amount * scale
        }
        var outOf = top
        right.forEachIndexed { i, n ->
            val (y, h) = rr[i]
            val bh = (n.amount * scale).coerceAtMost(h).coerceAtLeast(3f)
            val by = y + (h - bh) / 2
            band(xM + barW, outOf, n.amount * scale, xR, by, bh, n.color, hitRight == i)
            drawRoundRect(n.color, Offset(xR, by), Size(barW, bh), androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()))
            label(n.name, Money.format(n.amount, currency) + share(n.amount, outSum), xR + barW + 8.dp.toPx(), y + h / 2, alignEnd = false)
            if (hitRight == i) { tip = Triple("$account → ${n.name}", n.amount, share(n.amount, outSum).trim().removeSurrounding("(", ")") + " of money out"); tipAt = tapAt!! }
            outOf += n.amount * scale
        }
        drawRoundRect(midColor, Offset(xM, top), Size(barW * 1.4f, usable), androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()))
        // The account's name and what came in, above its bar.
        val mn = measurer.measure(account, midStyle, maxLines = 1)
        val mv = measurer.measure("${Money.format(inSum, currency)} in", valueStyle, maxLines = 1)
        drawText(mn, topLeft = Offset(xM + barW * 0.7f - mn.size.width / 2, top - mn.size.height - mv.size.height - 6.dp.toPx()))
        drawText(mv, topLeft = Offset(xM + barW * 0.7f - mv.size.width / 2, top - mv.size.height - 6.dp.toPx()))
        // The info box for a tapped row, kept inside the chart.
        tip?.let { (title, amount, note) ->
            val pad = 14.dp.toPx()
            val maxW = 240.dp.toPx().toInt()
            val t1 = measurer.measure(title, tipTitle, constraints = androidx.compose.ui.unit.Constraints(maxWidth = maxW))
            val t2 = measurer.measure(Money.format(amount, currency), tipValue)
            val t3 = measurer.measure(note, tipNote, constraints = androidx.compose.ui.unit.Constraints(maxWidth = maxW))
            val w = maxOf(t1.size.width, t2.size.width, t3.size.width) + pad * 2
            val h = t1.size.height + t2.size.height + t3.size.height + pad * 2 + 8.dp.toPx()
            val x = (tipAt.x + 12.dp.toPx()).coerceAtMost(size.width - w - 8.dp.toPx())
            val y = (tipAt.y - h - 12.dp.toPx()).coerceAtLeast(8.dp.toPx())
            drawRoundRect(Color(0xFF111827), Offset(x, y), Size(w, h), androidx.compose.ui.geometry.CornerRadius(16.dp.toPx()))
            drawText(t1, topLeft = Offset(x + pad, y + pad))
            drawText(t2, topLeft = Offset(x + pad, y + pad + t1.size.height + 4.dp.toPx()))
            drawText(t3, topLeft = Offset(x + pad, y + pad + t1.size.height + t2.size.height + 8.dp.toPx()))
        }
    }
}

/**
 * Where money goes, through one account: money in on the left (salary, moves from other accounts), the account in the
 * middle, and where it went on the right (moves out, spending, and what stayed). Pick the account with the chips.
 */
@Composable
private fun FlowChart(repo: Repo, s: Store, ym: YearMonth) {
    val l = repo.ledger
    val p = l.period(ym)
    val inMonth = s.txs.filter { it.time >= p.start && it.time < p.end }
    val accounts = s.accounts.sortedBy { it.order }
    val busiest = accounts.maxByOrNull { a -> inMonth.count { it.accountId == a.id || it.toAccountId == a.id } }?.id
    var pickedId by rememberSaveable { mutableStateOf<String?>(null) }
    val acc = accounts.firstOrNull { it.id == pickedId } ?: accounts.firstOrNull { it.id == busiest }
    val m = LocalMoneyColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    SectionCard(title = "Where money goes") {
        if (acc == null) { Muted("Add an account in Settings to see where its money goes."); return@SectionCard }
        if (accounts.size > 1) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(accounts, key = { it.id }) { a ->
                    FilterChip(selected = a.id == acc.id, onClick = { pickedId = a.id }, label = { Text(a.name) },
                        leadingIcon = { ItemIcon(a.icon, a.name, parseColor(a.color), 20.dp) })
                }
            }
            Gap(8.dp)
        }
        fun accColor(id: String?) = parseColor(s.accounts.firstOrNull { it.id == id }?.color ?: "#7A7468")
        val left = mutableListOf<FlowNode>()
        inMonth.filter { it.kind == TxKind.INCOME && it.accountId == acc.id }.groupBy { it.merchant.trim().ifEmpty { "Money in" } }
            .forEach { (n, list) -> left += FlowNode(n, list.sumOf { it.amount }, m.into) }
        inMonth.filter { it.kind == TxKind.TRANSFER && it.toAccountId == acc.id && it.accountId != null && it.accountId != acc.id }.groupBy { it.accountId!! }
            .forEach { (id, list) -> left += FlowNode(accountName(s, id), list.sumOf { it.toAmount ?: it.amount }, accColor(id)) }
        val right = mutableListOf<FlowNode>()
        inMonth.filter { it.kind == TxKind.TRANSFER && it.accountId == acc.id && it.toAccountId != null && it.toAccountId != acc.id }.groupBy { it.toAccountId!! }
            .forEach { (id, list) -> right += FlowNode(accountName(s, id), list.sumOf { it.amount }, accColor(id)) }
        val spent = inMonth.filter { it.kind == TxKind.SPEND && it.accountId == acc.id }.sumOf { it.amount }
        val inSum = left.sumOf { it.amount }
        left.sortByDescending { it.amount }
        right.sortByDescending { it.amount }
        if (spent > 0) right += FlowNode("Spending", spent, m.out)
        val kept = inSum - right.sumOf { it.amount }
        if (kept > 0) right += FlowNode("Net retained", kept, m.into)
        if (left.isEmpty() && right.isEmpty()) { Muted("No money went in or out of ${acc.name} in ${monthName(ym)}."); return@SectionCard }

        val grow = remember(ym, acc.id) { Animatable(0f) }
        LaunchedEffect(ym, acc.id) { grow.animateTo(1f, tween(900)) }
        val measurer = androidx.compose.ui.text.rememberTextMeasurer()
        val nameStyle = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurface)
        val valueStyle = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        val midColor = accColor(acc.id)
        val midStyle = MaterialTheme.typography.titleSmall.copy(color = midColor)
        val rows = maxOf(left.size, right.size)
        val height = (200 + 44 * (rows - 3).coerceAtLeast(0)).coerceAtMost(420).dp
        // The chart, drawn at any size: small in the card, and larger on its full screen page.
        // [big] is the full screen page: wider label columns, more room between rows and names on up to two lines,
        // so every name and amount shows in full instead of being cut short.
        val chart: @Composable (Modifier, Boolean) -> Unit = { mod, big -> Canvas(mod) {
            val nodeW = (if (big) 12 else 10).dp.toPx()
            val gap = (if (big) 28 else 16).dp.toPx()
            val leftRoom = if (big) size.width * 0.3f else 74.dp.toPx()
            val rightRoom = if (big) size.width * 0.3f else 92.dp.toPx()
            val midLabel = 40.dp.toPx()
            val xL = leftRoom
            val xR = size.width - rightRoom - nodeW
            val xM = (xL + xR) / 2
            val usable = size.height - midLabel
            val midValue = maxOf(inSum, right.sumOf { it.amount }).coerceAtLeast(1)
            fun side(list: List<FlowNode>) = if (list.isEmpty()) Float.MAX_VALUE else (usable - gap * (list.size - 1)) / list.sumOf { it.amount }.toFloat()
            val scale = minOf(side(left), side(right), usable / midValue.toFloat())
            val midH = midValue * scale
            val midTop = (usable - midH) / 2
            fun band(x0: Float, y0: Float, x1: Float, y1: Float, h: Float, c: Color) {
                val mid = (x0 + x1) / 2
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(x0, y0); cubicTo(mid, y0, mid, y1, x1, y1); lineTo(x1, y1 + h); cubicTo(mid, y1 + h, mid, y0 + h, x0, y0 + h); close()
                }
                drawPath(path, c.copy(alpha = 0.35f))
            }
            fun label(n: FlowNode, x: Float, yMid: Float, room: Float, alignEnd: Boolean) {
                val name = measurer.measure(n.name, nameStyle, maxLines = if (big) 2 else 1, overflow = TextOverflow.Ellipsis, constraints = androidx.compose.ui.unit.Constraints(maxWidth = room.toInt()))
                val value = measurer.measure(Money.short(n.amount, acc.currency), valueStyle, maxLines = 1)
                val h = name.size.height + value.size.height
                val y = (yMid - h / 2).coerceIn(0f, size.height - h)
                drawText(name, topLeft = Offset(if (alignEnd) x - name.size.width else x, y))
                drawText(value, topLeft = Offset(if (alignEnd) x - value.size.width else x, y + name.size.height))
            }
            fun stack(list: List<FlowNode>): List<Float> {
                val total = list.sumOf { it.amount } * scale + gap * (list.size - 1)
                var y = (usable - total) / 2
                return list.map { n -> y.also { y += n.amount * scale + gap } }
            }
            val lTops = stack(left)
            val rTops = stack(right)
            clipRect(right = size.width * grow.value) {
                var into = midTop
                left.forEachIndexed { i, n -> val h = n.amount * scale; band(xL + nodeW, lTops[i], xM, into, h, n.color); into += h }
                var outOf = midTop
                right.forEachIndexed { i, n -> val h = n.amount * scale; band(xM + nodeW, outOf, xR, rTops[i], h, n.color); outOf += h }
                left.forEachIndexed { i, n ->
                    val h = (n.amount * scale).coerceAtLeast(3f)
                    drawRoundRect(n.color, Offset(xL, lTops[i]), Size(nodeW, h), androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()))
                    label(n, xL - 6.dp.toPx(), lTops[i] + h / 2, leftRoom - 8.dp.toPx(), true)
                }
                right.forEachIndexed { i, n ->
                    val h = (n.amount * scale).coerceAtLeast(3f)
                    drawRoundRect(n.color, Offset(xR, rTops[i]), Size(nodeW, h), androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()))
                    label(n, xR + nodeW + 6.dp.toPx(), rTops[i] + h / 2, rightRoom - 8.dp.toPx(), false)
                }
                drawRoundRect(midColor, Offset(xM, midTop), Size(nodeW * 1.6f, midH.coerceAtLeast(3f)), androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()))
                val mn = measurer.measure(acc.name, midStyle, maxLines = 1, overflow = TextOverflow.Ellipsis, constraints = androidx.compose.ui.unit.Constraints(maxWidth = (xR - xL).toInt()))
                val mv = measurer.measure("${Money.short(inSum, acc.currency)} in", valueStyle, maxLines = 1)
                val my = (midTop + midH + 6.dp.toPx()).coerceAtMost(size.height - mn.size.height - mv.size.height)
                drawText(mn, topLeft = Offset(xM + nodeW * 0.8f - mn.size.width / 2, my))
                drawText(mv, topLeft = Offset(xM + nodeW * 0.8f - mv.size.width / 2, my + mn.size.height))
            }
        } }
        var full by rememberSaveable { mutableStateOf(false) }
        chart(Modifier.fillMaxWidth().height(height).clickable(onClickLabel = "Open full screen") { full = true }, false)
        Muted("Tap the chart to open it full screen and zoom in.")
        // Tall enough that each name and amount has its own space beside its bar.
        if (full) FullFlow(acc.name, monthName(ym), acc.currency, left, right, inSum, midColor, { full = false })
    }
    // Every account's money in and out this month, in S$ so the bars compare. Tapping a row shows its chart above.
    val rows = accounts.mapNotNull { a ->
        val inA = inMonth.filter { it.kind == TxKind.INCOME && it.accountId == a.id }.sumOf { l.sgd(s, it) } +
            inMonth.filter { it.kind == TxKind.TRANSFER && it.toAccountId == a.id && it.accountId != a.id }.sumOf { l.toSgd(s, it.toAmount ?: it.amount, a.id) }
        val outA = inMonth.filter { (it.kind == TxKind.SPEND || it.kind == TxKind.TRANSFER) && it.accountId == a.id && it.toAccountId != a.id }.sumOf { l.sgd(s, it) }
        if (inA == 0L && outA == 0L) null else Triple(a, inA, outA)
    }
    if (rows.isNotEmpty()) SectionCard(title = "Every account in ${monthName(ym)}") {
        val top = rows.maxOf { maxOf(it.second, it.third) }.coerceAtLeast(1).toFloat()
        rows.forEachIndexed { i, (a, inA, outA) ->
            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { pickedId = a.id }.padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ItemIcon(a.icon, a.name, parseColor(a.color), 40.dp)
                HGap()
                Column(Modifier.weight(1f)) {
                    Text(a.name, style = MaterialTheme.typography.bodyLarge, fontWeight = if (a.id == acc?.id) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Gap(6.dp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { Box(Modifier.fillMaxWidth(inA / top).height(6.dp).clip(RoundedCornerShape(3.dp)).background(m.into)) }
                        Box(Modifier.padding(horizontal = 4.dp).width(1.dp).height(14.dp).background(MaterialTheme.colorScheme.outlineVariant))
                        Box(Modifier.weight(1f)) { Box(Modifier.fillMaxWidth(outA / top).height(6.dp).clip(RoundedCornerShape(3.dp)).background(m.out)) }
                    }
                }
                HGap()
                Column(horizontalAlignment = Alignment.End) {
                    Text("in ${Money.short(inA)}", style = MaterialTheme.typography.bodySmall, color = m.into, fontWeight = FontWeight.Medium)
                    Text("out ${Money.short(outA)}", style = MaterialTheme.typography.bodySmall, color = m.out, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
    }
}

/** The month as a statement: money in, money out, a line, what's left. A box opens the comparison once last month has data. */
@Composable
private fun MonthGlance(repo: Repo, s: Store, ym: YearMonth, modifier: Modifier, onCompare: () -> Unit) {
    val l = repo.ledger
    val p = l.period(ym)
    val moneyIn = l.moneyIn(s, p)
    val spent = l.spent(s, p)
    val c = monthCompare(repo, s, ym)
    SectionCard(modifier) {
        Statement(moneyIn, spent)
        if (c.hasBefore) {
            Gap(10.dp)
            CompareBox(c, onCompare)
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

