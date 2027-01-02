@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.thangkieu.purrse.ui

import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.gestures.draggable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thangkieu.purrse.core.AccountType
import com.thangkieu.purrse.core.Money
import com.thangkieu.purrse.core.format
import com.thangkieu.purrse.core.short
import com.thangkieu.purrse.core.Pattern
import com.thangkieu.purrse.core.Period
import com.thangkieu.purrse.core.Store
import com.thangkieu.purrse.core.TxKind
import com.thangkieu.purrse.data.Repo
import java.time.LocalDate
import java.time.YearMonth

// Round 4: the pieces drawn in the prototype that more than one screen uses.

/** Material's swap_vert arrows, drawn here because Purrse only ships the core icons. */
val SwapVertIcon: ImageVector = ImageVector.Builder("SwapVert", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = SolidColor(Color.Black)) {
        moveTo(16f, 17.01f); verticalLineTo(10f); horizontalLineTo(14f); verticalLineTo(17.01f); horizontalLineTo(11f)
        lineTo(15f, 21f); lineTo(19f, 17.01f); close()
        moveTo(9f, 3f); lineTo(5f, 6.99f); horizontalLineTo(8f); verticalLineTo(14f); horizontalLineTo(10f); verticalLineTo(6.99f); horizontalLineTo(13f); close()
    }
}.build()

/** A checkbox with rounder corners than Material's, as in the design. */
@Composable
fun RoundCheck(checked: Boolean, onChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(7.dp)
    val c = MaterialTheme.colorScheme
    Box(
        modifier.size(48.dp).then(if (onChange != null) Modifier.clip(RoundedCornerShape(24.dp)).clickable { onChange(!checked) } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(22.dp).clip(shape)
                .background(if (checked) c.primary else Color.Transparent)
                .border(2.dp, if (checked) c.primary else c.onSurfaceVariant, shape),
            contentAlignment = Alignment.Center,
        ) { if (checked) Icon(Icons.Filled.Check, "Ticked", Modifier.size(16.dp), tint = c.onPrimary) }
    }
}

/**
 * Slide a row left to show a Delete button; tap it to delete. A full swipe, past most of the row, deletes at once.
 * [onDelete] usually asks first, and the row slides back either way.
 */
@Composable
fun SwipeToDelete(onDelete: () -> Unit, shape: RoundedCornerShape = RoundedCornerShape(20.dp), content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val revealPx = with(density) { 104.dp.toPx() }
    var widthPx by remember { mutableStateOf(1f) }
    val x = remember { androidx.compose.animation.core.Animatable(0f) }
    fun settle(to: Float) = scope.launch { x.animateTo(to, androidx.compose.animation.core.spring(stiffness = 600f)) }
    Box(Modifier.clip(shape).onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }) {
        // The red layer behind the row, with the Delete button at its right end.
        if (x.value < 0f) Box(Modifier.matchParentSize().background(MaterialTheme.colorScheme.error), contentAlignment = Alignment.CenterEnd) {
            Row(
                Modifier.fillMaxHeight().width(with(density) { (-x.value).coerceAtLeast(revealPx).toDp() }).clickable { settle(0f); onDelete() },
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(LineIcons.Trash, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onError)
                HGap(6.dp)
                Text("Delete", color = MaterialTheme.colorScheme.onError, fontWeight = FontWeight.SemiBold)
            }
        }
        Box(
            Modifier.offset { androidx.compose.ui.unit.IntOffset(x.value.toInt(), 0) }
                .draggable(
                    orientation = androidx.compose.foundation.gestures.Orientation.Horizontal,
                    state = androidx.compose.foundation.gestures.rememberDraggableState { d -> scope.launch { x.snapTo((x.value + d).coerceIn(-widthPx, 0f)) } },
                    onDragStopped = { v ->
                        when {
                            x.value < -widthPx * 0.6f || (v < -3000f && x.value < -revealPx) -> { settle(0f); onDelete() }
                            x.value < -revealPx / 2 || v < -800f -> settle(-revealPx)
                            else -> settle(0f)
                        }
                    },
                ),
        ) {
            content()
            // While Delete shows, a tap on the row slides it back instead of opening it.
            if (x.value < 0f) Box(Modifier.matchParentSize().clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { settle(0f) })
        }
    }
}

/** A yes or no before something is deleted. */
@Composable
fun ConfirmDelete(title: String, text: String, onYes: () -> Unit, onNo: () -> Unit) {
    AlertDialog(
        onDismissRequest = onNo,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onYes) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = onNo) { Text("Cancel") } },
    )
}

/** The ⋮ button with its menu. */
@Composable
fun MoreMenu(items: List<MenuItem>) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Filled.MoreVert, "More") }
        DropdownMenu(
            open, { open = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = Color.White,
            tonalElevation = 0.dp,
            shadowElevation = 10.dp,
        ) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item.label, style = MaterialTheme.typography.bodyLarge, color = Color(0xFF1F1D1A)) },
                    leadingIcon = item.icon?.let { { Icon(it, null, Modifier.size(22.dp), tint = Color(0xFF1F1D1A)) } },
                    onClick = { open = false; item.onClick() },
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                )
            }
        }
    }
}

/** One row of a ⋮ menu: its words, the line icon beside them and what it does. */
class MenuItem(val label: String, val icon: ImageVector? = null, val onClick: () -> Unit)

/** Money in, money out, a line, and what is left, in the same size. No signs: green is in, red is out. */
@Composable
fun Statement(moneyIn: Long, moneyOut: Long, modifier: Modifier = Modifier) {
    val m = LocalMoneyColors.current
    val net = moneyIn - moneyOut
    Column(modifier.fillMaxWidth()) {
        StatementLine("Money in", Money.format(moneyIn), m.into)
        StatementLine("Money out", Money.format(moneyOut), m.out)
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Spacer(Modifier.weight(1f))
            HorizontalDivider(Modifier.width(140.dp), thickness = 1.5.dp, color = MaterialTheme.colorScheme.outline)
        }
        StatementLine("", Money.format(kotlin.math.abs(net)), if (net < 0) m.out else m.into)
    }
}

@Composable
private fun StatementLine(label: String, value: String, color: Color) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = color, maxLines = 1)
    }
}

/** This month so far against the same days of last month. */
class MonthCompare(val ym: YearMonth, val day: Int, val inNow: Long, val inBefore: Long, val outNow: Long, val outBefore: Long, val cats: List<Triple<com.thangkieu.purrse.core.Category?, Long, Long>>) {
    val hasBefore get() = inBefore > 0 || outBefore > 0
}

fun monthCompare(repo: Repo, s: Store, ym: YearMonth): MonthCompare {
    val l = repo.ledger
    val today = LocalDate.now()
    val day = if (ym == YearMonth.from(today)) today.dayOfMonth else ym.lengthOfMonth()
    val now = l.period(ym)
    val prevYm = ym.minusMonths(1)
    val prev = l.period(prevYm)
    val d = day.coerceIn(1, prevYm.lengthOfMonth())
    val cut = minOf(prev.end, prevYm.atDay(d).plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli())
    val before = Period(prev.start, cut, prevYm)
    fun moneyIn(p: Period) = l.moneyIn(s, p)
    val a = l.byCategory(s, now).associate { it.first?.id to it }
    val b = l.byCategory(s, before).associate { it.first?.id to it }
    val cats = (a.keys + b.keys).distinct().map { id -> Triple(a[id]?.first ?: b[id]?.first, a[id]?.second ?: 0L, b[id]?.second ?: 0L) }
        .sortedByDescending { it.second }
    return MonthCompare(ym, day, moneyIn(now), moneyIn(before), l.spent(s, now), l.spent(s, before), cats)
}

/** The box on Home that opens the comparison. Shown only when last month has data. */
@Composable
fun CompareBox(c: MonthCompare, onClick: () -> Unit) {
    val m = LocalMoneyColors.current
    val diff = c.outNow - c.outBefore
    val last = monthName(c.ym.minusMonths(1))
    Surface(onClick = onClick, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            val text = buildAnnotatedString {
                when {
                    diff == 0L -> append("The same spent as by this day in $last")
                    else -> {
                        withStyle(SpanStyle(color = if (diff > 0) m.out else m.into, fontWeight = FontWeight.SemiBold)) { append(Money.short(kotlin.math.abs(diff))) }
                        append(if (diff > 0) " more spent than by this day in $last" else " less spent than by this day in $last")
                    }
                }
            }
            Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** The comparison sheet: money in and out, then each category, this month against the same days last month. */
@Composable
fun CompareSheet(c: MonthCompare, onClose: () -> Unit) {
    val last = monthName(c.ym.minusMonths(1))
    PurrseSheet(onClose) {
        Text("${monthName(c.ym)} against $last", style = MaterialTheme.typography.titleLarge)
        Muted("Day 1 to ${c.day} of each month")
        Gap()
        SectionCard {
            CompareHead(monthName(c.ym).take(3), last.take(3))
            CompareRow("Money in", c.inNow, c.inBefore, LocalMoneyColors.current.into)
            CompareRow("Money out", c.outNow, c.outBefore, LocalMoneyColors.current.out)
        }
        Gap()
        SectionCard(title = "By category") {
            CompareHead(monthName(c.ym).take(3), last.take(3))
            val max = c.cats.maxOfOrNull { maxOf(it.second, it.third) }?.coerceAtLeast(1) ?: 1
            c.cats.forEach { (cat, now, before) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    ItemIcon(cat?.icon, cat?.name ?: "?", parseColor(cat?.color ?: "#8C8577"), 32.dp)
                    HGap(10.dp)
                    Column(Modifier.weight(1f)) {
                        Text(cat?.name ?: "No category", style = MaterialTheme.typography.bodyMedium)
                        Gap(4.dp)
                        Bar(now.toFloat() / max, parseColor(cat?.color ?: "#8C8577"))
                        Gap(2.dp)
                        Bar(before.toFloat() / max, parseColor(cat?.color ?: "#8C8577").copy(alpha = 0.3f))
                    }
                    HGap(10.dp)
                    Column(horizontalAlignment = Alignment.End) {
                        Text(Money.short(now), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Muted(Money.short(before))
                    }
                }
            }
            Muted("Dark bars are ${monthName(c.ym)}, light bars $last.")
        }
    }
}

@Composable
private fun CompareHead(a: String, b: String) {
    Row(Modifier.fillMaxWidth()) {
        Spacer(Modifier.weight(1f))
        Text(a, Modifier.width(92.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.End)
        Text(b, Modifier.width(92.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.End)
    }
}

@Composable
private fun CompareRow(label: String, now: Long, before: Long, color: Color) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, maxLines = 1, softWrap = false)
        Text(Money.short(now), Modifier.width(92.dp), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = color, textAlign = androidx.compose.ui.text.style.TextAlign.End, maxLines = 1)
        Text(Money.short(before), Modifier.width(92.dp), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.End, maxLines = 1)
    }
}

@Composable
fun Bar(fraction: Float, color: Color) {
    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.surfaceContainer)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(6.dp).clip(RoundedCornerShape(3.dp)).background(color))
    }
}

// ---------------- Spending by category, full screen ----------------

/** Like the design: the pie with the month's total inside, then one card of categories, each with its share and a bar. */
@Composable
fun CategorySpendScreen(repo: Repo, s: Store, ymText: String, nav: Nav) {
    val ym = YearMonth.parse(ymText)
    val byCat = repo.ledger.byCategory(s, repo.ledger.period(ym))
    val total = byCat.sumOf { it.second }.coerceAtLeast(1)
    val max = byCat.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
    val out = LocalMoneyColors.current.out
    Scaffold(topBar = { BackBar("Spending by category", nav) }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Box(Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                    androidx.compose.foundation.Canvas(Modifier.size(210.dp)) {
                        val stroke = 34.dp.toPx()
                        val inset = stroke / 2
                        val arc = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
                        var start = -90f
                        byCat.forEach { (c, v) ->
                            val sweep = v.toFloat() / total * 360f
                            drawArc(parseColor(c?.color ?: "#8C8577"), start, (sweep - 1.5f).coerceAtLeast(0.5f), false,
                                androidx.compose.ui.geometry.Offset(inset, inset), arc, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                            start += sweep
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Muted(monthName(ym))
                        Text(Money.format(byCat.sumOf { it.second }), style = MaterialTheme.typography.titleLarge, color = out)
                    }
                }
            }
            if (byCat.isEmpty()) item { Muted("Nothing spent in ${monthName(ym)} yet.") }
            else item {
                Surface(shape = RoundedCornerShape(24.dp), color = cardColor(), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        byCat.forEach { (c, v) ->
                            val color = parseColor(c?.color ?: "#8C8577")
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { nav.push(Screen.CategoryTxs(c?.id, ymText)) }.padding(vertical = 10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ItemIcon(c?.icon, c?.name ?: "?", color, 40.dp)
                                    HGap()
                                    Column(Modifier.weight(1f)) {
                                        Text(c?.name ?: "No category", style = MaterialTheme.typography.bodyLarge)
                                        Muted("${v * 100 / total}% of spending")
                                    }
                                    Text(Money.format(v), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = out)
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Gap(8.dp)
                                Bar(v.toFloat() / max, color)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One category's transactions in a month. */
@Composable
fun CategoryTxsScreen(repo: Repo, s: Store, catId: String?, ymText: String, nav: Nav, openTx: (String) -> Unit) {
    val ym = YearMonth.parse(ymText)
    val p = repo.ledger.period(ym)
    val cat = s.categories.firstOrNull { it.id == catId }
    val list = repo.ledger.spends(s, p).filter { it.categoryId == catId }.sortedByDescending { it.time }
    Scaffold(topBar = { BackBar("${cat?.name ?: "No category"} in ${monthName(ym)}", nav) }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Muted("${list.size} transaction${if (list.size == 1) "" else "s"} · ${Money.format(list.sumOf { repo.ledger.sgd(s, it) })}") }
            items(list, key = { it.id }) { t -> TxRow(s, t) { openTx(t.id) } }
        }
    }
}

// ---------------- Account details, full screen ----------------

@Composable
fun AccountDetailScreen(repo: Repo, s: Store, id: String, nav: Nav, toast: (String) -> Unit, openTx: (String) -> Unit) {
    val a = s.accounts.firstOrNull { it.id == id }
    if (a == null) { LaunchedEffect(Unit) { nav.back() }; return }
    val l = repo.ledger
    val p = l.period(YearMonth.now())
    var setting by remember { mutableStateOf(false) }
    Scaffold(topBar = {
        BackBar(a.name, nav) {
            MoreMenu(listOf(MenuItem("Edit account", LineIcons.Pencil) { nav.push(Screen.AccountEdit(a.id)) }, MenuItem("Set balance", LineIcons.Wallet) { setting = true }))
        }
    }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ItemIcon(a.icon, a.name, parseColor(a.color), 52.dp)
                    HGap()
                    Column {
                        val bal = l.balance(s, a.id)
                        val hide = s.settings.hideBalances
                        Text(if (hide) masked(a.currency) else Money.format(bal, a.currency), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                        if (a.currency != com.thangkieu.purrse.core.Currencies.SGD && !hide) Muted(aboutSgd(s, bal, a.currency))
                        Muted(updatedText(l.lastUpdated(s, a.id)))
                    }
                }
            }
            item {
                SectionCard {
                    InfoBlock("What it's for", a.job.ifEmpty { typeLabel(a.type) })
                    InfoBlock("Currency", com.thangkieu.purrse.core.Currencies.of(a.currency).let { "${it.code} · ${it.name}" })
                    InfoBlock("Monthly limit", a.monthlyLimit?.let { "${Money.short(l.spent(s, p, a.id), a.currency)} of ${Money.short(it, a.currency)} this month" } ?: "None")
                    InfoBlock("Meant for", if (a.meantFor.isEmpty()) "Anything" else a.meantFor.mapNotNull { c -> s.categories.firstOrNull { it.id == c }?.name }.joinToString(", "))
                    InfoBlock("Card digits", if (a.last4.isEmpty()) "None" else a.last4.joinToString(", ") { "··$it" })
                    if (a.billFromId != null) InfoBlock("Bill paid from", accountName(s, a.billFromId))
                }
            }
            item { Text("Latest here", style = MaterialTheme.typography.titleMedium) }
            val latest = s.txs.filter { it.accountId == a.id || it.toAccountId == a.id }.sortedByDescending { it.time }.take(20)
            if (latest.isEmpty()) item { Muted("Nothing yet.") }
            items(latest, key = { it.id }) { t -> TxRow(s, t, viewing = a.id) { openTx(t.id) } }
        }
    }
    if (setting) SetBalanceSheet(repo, s, a.id, toast) { setting = false }
}

/** A label above its value, so long values wrap instead of squeezing the label. */
@Composable
fun InfoBlock(label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun SetBalanceSheet(repo: Repo, s: Store, id: String, toast: (String) -> Unit, onClose: () -> Unit) {
    val a = s.accounts.firstOrNull { it.id == id } ?: return
    var real by remember { mutableStateOf("") }
    PurrseSheet(onClose) {
        Text("Set the balance", style = MaterialTheme.typography.titleLarge)
        Gap(8.dp)
        Muted((if (a.type == AccountType.CARD) "For a card, enter what you owe. " else "") + "Any gap is saved as untracked (interest, cashback, fees). It never counts as spending.")
        Gap()
        AmountField(real, { real = it }, label = "Balance in your bank app (${com.thangkieu.purrse.core.Currencies.of(a.currency).symbol})")
        Gap()
        Row(Modifier.fillMaxWidth()) {
            Spacer(Modifier.weight(1f))
            Button(onClick = {
                val v = Money.parse(real) ?: return@Button
                val signed = if (a.type == AccountType.CARD) -v else v
                repo.launchUpdate { st -> repo.ledger.setRealBalance(st, a.id, signed, System.currentTimeMillis(), Repo.newId()) }
                toast("Balance set")
                onClose()
            }, enabled = Money.parse(real) != null, shapes = ButtonDefaults.shapes()) { Text("Set balance") }
        }
    }
}

// ---------------- Bank apps ----------------

/** An installed app's own icon, or a letter if it isn't on this phone. */
@Composable
fun AppIcon(pkg: String, label: String, size: Dp = 40.dp) {
    val context = LocalContext.current
    val bmp = remember(pkg) {
        runCatching {
            val d: Drawable = context.packageManager.getApplicationIcon(pkg)
            val px = (size.value * context.resources.displayMetrics.density).toInt().coerceAtLeast(1)
            val b = android.graphics.Bitmap.createBitmap(px, px, android.graphics.Bitmap.Config.ARGB_8888)
            val cv = android.graphics.Canvas(b)
            d.setBounds(0, 0, px, px)
            d.draw(cv)
            b.asImageBitmap()
        }.getOrNull()
    }
    if (bmp != null) Image(bmp, label, Modifier.size(size).clip(RoundedCornerShape(size * 0.28f)), contentScale = ContentScale.Crop)
    else ItemIcon(null, label.ifBlank { "?" }, MaterialTheme.colorScheme.primary, size)
}

// ---------------- Parsers ----------------

/**
 * The example alert with the picked-out words as filled tags: amount in the accent, shop in orange, card digits in grey.
 * Parsers taught before tags were saved have no word positions, so the amount and card digits are found in the text.
 */
@Composable
fun taggedExample(p: Pattern): AnnotatedString {
    val accent = MaterialTheme.colorScheme.primary
    val shop = Color(0xFFB4461F)
    val card = Color(0xFF5E5A52)
    val text = p.example
    val tokens = Regex("""\S+""").findAll(text).toList()
    fun span(l: List<Int>?): IntRange? {
        if (l == null || l.size != 2 || l[0] !in tokens.indices || l[1] !in tokens.indices) return null
        return tokens[l[0]].range.first..tokens[l[1]].range.last
    }
    val marks = mutableListOf<Pair<IntRange, Color>>()
    span(p.amountSpan)?.let { marks.add(it to accent) }
    span(p.shopSpan)?.let { marks.add(it to shop) }
    span(p.cardSpan)?.let { marks.add(it to card) }
    if (p.amountSpan == null) Regex("""(?:SGD|S\$|USD|US\$|MYR|RM|VND|JPY|TWD|NT\$|CNY|RMB)\s?[\d,]+(?:\.\d{1,2})?""").find(text)?.let { marks.add(it.range to accent) }
    if (p.cardSpan == null) Regex("""(?i)(?:ending|a/c|acct?|card)\D{0,12}(\d{4})\b""").find(text)?.groups?.get(1)?.range?.let { marks.add(it to card) }
    val sorted = marks.sortedBy { it.first.first }.fold(mutableListOf<Pair<IntRange, Color>>()) { acc, m -> if (acc.isEmpty() || m.first.first > acc.last().first.last) acc.add(m); acc }
    return buildAnnotatedString {
        var at = 0
        sorted.forEach { (r, c) ->
            append(text.substring(at, r.first))
            // The tag's colour is kept as an annotation; TaggedText draws a rounded box behind it.
            pushStringAnnotation("tag", c.value.toString())
            withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Medium)) { append("\u00A0" + text.substring(r.first, r.last + 1) + "\u00A0") }
            pop()
            at = r.last + 1
        }
        if (at < text.length) append(text.substring(at))
    }
}

/** The example text with a rounded box, 6dp corners, behind each tag, split per line when a tag wraps. */
@Composable
fun TaggedText(text: AnnotatedString) {
    var layout by remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
    val tags = remember(text) { text.getStringAnnotations("tag", 0, text.length) }
    val fontSize = MaterialTheme.typography.bodyMedium.fontSize
    Text(
        text, style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 24.sp), maxLines = 3, overflow = TextOverflow.Ellipsis,
        onTextLayout = { layout = it },
        modifier = Modifier.drawBehind {
            val l = layout ?: return@drawBehind
            val radius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx())
            tags.forEach { t ->
                val color = Color(t.item.toULong())
                val end = t.end.coerceAtMost(l.layoutInput.text.length)
                if (t.start >= end) return@forEach
                val first = l.getLineForOffset(t.start)
                val last = l.getLineForOffset(end - 1)
                for (line in first..last) {
                    if (line >= l.lineCount) break
                    val s = if (line == first) t.start else l.getLineStart(line)
                    val e = if (line == last) end else l.getLineEnd(line, visibleEnd = true)
                    if (s >= e) continue
                    val left = l.getHorizontalPosition(s, true)
                    val right = l.getHorizontalPosition(e, true).let { if (line != last) l.getLineRight(line) else it }
                    // Every box is the same height, set from the text size around the baseline, so lines match.
                    val fontPx = fontSize.toPx()
                    val baseline = l.getLineBaseline(line)
                    val top = baseline - fontPx * 1.02f
                    val bottom = baseline + fontPx * 0.34f
                    drawRoundRect(color, androidx.compose.ui.geometry.Offset(minOf(left, right), top), androidx.compose.ui.geometry.Size(kotlin.math.abs(right - left), bottom - top), radius)
                }
            }
        },
    )
}

/** One parser: the app's icon and name, what kind of money, the tagged example, then its account and category. */
@Composable
fun ParserCard(s: Store, p: Pattern, onClick: () -> Unit) {
    val cat = s.categories.firstOrNull { it.id == p.categoryId }
    val appName = s.settings.seenApps[p.app] ?: if (p.app.isEmpty()) "Any app" else p.app
    Surface(onClick = onClick, shape = RoundedCornerShape(20.dp), color = cardColor(), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (p.app.isEmpty()) ItemIcon(null, "Any", MaterialTheme.colorScheme.primary, 36.dp) else AppIcon(p.app, appName, 36.dp)
                HGap(10.dp)
                Column(Modifier.weight(1f)) {
                    Text(appName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Muted(directionText(p.direction).replaceFirstChar { it.uppercase() })
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Gap(8.dp)
            TaggedText(taggedExample(p))
            Gap(6.dp)
            Muted(listOfNotNull(p.accountId?.let { "Counted under ${accountName(s, it)}" }, cat?.let { "Always ${it.name}" }).joinToString(" · ").ifEmpty { "Account from card digits · category from the shop" })
        }
    }
}

// ---------------- The prototype's own line icons ----------------

private fun lineIcon(name: String, vararg paths: String): ImageVector {
    val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
    paths.forEach { d ->
        b.addPath(
            androidx.compose.ui.graphics.vector.PathParser().parsePathString(d).toNodes(),
            stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = androidx.compose.ui.graphics.StrokeCap.Round, strokeLineJoin = androidx.compose.ui.graphics.StrokeJoin.Round,
        )
    }
    return b.build()
}

/** The bottom bar and Add icons from the design, drawn as lines like the prototype. */
object LineIcons {
    val Wallet = lineIcon("Wallet", "M6.5 6h11a3 3 0 0 1 3 3v7a3 3 0 0 1 -3 3h-11a3 3 0 0 1 -3 -3v-7a3 3 0 0 1 3 -3z", "M15 12.5h3")
    val List = lineIcon(
        "List", "M8 7h12M8 12h12M8 17h12",
        "M3.6 7a0.9 0.9 0 1 0 1.8 0a0.9 0.9 0 1 0 -1.8 0z", "M3.6 12a0.9 0.9 0 1 0 1.8 0a0.9 0.9 0 1 0 -1.8 0z", "M3.6 17a0.9 0.9 0 1 0 1.8 0a0.9 0.9 0 1 0 -1.8 0z",
    )
    val Flow = lineIcon("Flow", "M4 6h5c4 0 4 6 8 6h3M4 18h5c4 0 4-6 8-6")
    val Gear = lineIcon(
        "Gear", "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z",
        "M12 2.5v3M12 18.5v3M2.5 12h3M18.5 12h3M5.3 5.3l2.1 2.1M16.6 16.6l2.1 2.1M5.3 18.7l2.1-2.1M16.6 7.4l2.1-2.1",
    )
    val Plus = lineIcon("Plus", "M12 5v14M5 12h14")
    val Tag = lineIcon("Tag", "M4 12V5h7l9 9-7 7z", "M7.2 8.5a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0z")
    val Repeat = lineIcon("Repeat", "M5 9a6 6 0 0 1 11 -2l2 2M19 15a6 6 0 0 1 -11 2l-2 -2", "M18 5v4h-4M6 19v-4h4")
    val Lock = lineIcon("Lock", "M7 11h10a2 2 0 0 1 2 2v6a2 2 0 0 1 -2 2H7a2 2 0 0 1 -2 -2v-6a2 2 0 0 1 2 -2z", "M8 11V8a4 4 0 0 1 8 0v3")
    val Eye = lineIcon("Eye", "M2.5 12s3.5-6.5 9.5-6.5s9.5 6.5 9.5 6.5s-3.5 6.5-9.5 6.5s-9.5-6.5-9.5-6.5z", "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z")
    val EyeOff = lineIcon("EyeOff", "M2.5 12s3.5-6.5 9.5-6.5c1.6 0 3 .4 4.3 1.1M21.5 12s-3.5 6.5-9.5 6.5c-1.6 0-3-.4-4.3-1.1", "M4 4l16 16")
    val Check = lineIcon("Check", "M5 12.5l4.5 4.5L19 7.5")
    val Flag = lineIcon("Flag", "M6 21V4M6 4h11l-2 4l2 4H6")
    val Calendar = lineIcon("Calendar", "M6.5 5h11a2.5 2.5 0 0 1 2.5 2.5v10a2.5 2.5 0 0 1 -2.5 2.5h-11a2.5 2.5 0 0 1 -2.5 -2.5v-10a2.5 2.5 0 0 1 2.5 -2.5z", "M4 10h16M9 3v4M15 3v4")
    val Swap = lineIcon("Swap", "M4 8h14l-3.5 -3.5M20 16H6l3.5 3.5")
    val Bell = lineIcon("Bell", "M6 16V11a6 6 0 0 1 12 0v5l1.5 2h-15z", "M10 20.5h4")
    val Phone = lineIcon("Phone", "M9.5 3h5a2.5 2.5 0 0 1 2.5 2.5v13a2.5 2.5 0 0 1 -2.5 2.5h-5a2.5 2.5 0 0 1 -2.5 -2.5v-13a2.5 2.5 0 0 1 2.5 -2.5z", "M11 18h2")
    val TextT = lineIcon("TextT", "M5 6h14M12 6v13M8 19h8")
    val Sun = lineIcon("Sun", "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0z", "M12 3v2M12 19v2M3 12h2M19 12h2M5.6 5.6l1.4 1.4M17 17l1.4 1.4M5.6 18.4L7 17M17 7l1.4 -1.4")
    val Image = lineIcon("Image", "M7 5h10a3 3 0 0 1 3 3v8a3 3 0 0 1 -3 3h-10a3 3 0 0 1 -3 -3v-8a3 3 0 0 1 3 -3z", "M7.4 10a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0z", "M5 17l5 -4l4 3l2 -2l3 3")
    val Store = lineIcon("Store", "M4 9l1.5 -5h13l1.5 5M4 9h16v11H4zM9 20v-6h6v6M4 9a2.7 2.7 0 0 0 5.3 0a2.7 2.7 0 0 0 5.4 0a2.7 2.7 0 0 0 5.3 0")
    val External = lineIcon("External", "M15 3h6v6M10 14L21 3M18 13v6a2 2 0 0 1 -2 2H5a2 2 0 0 1 -2 -2V8a2 2 0 0 1 2 -2h6")
    val Cloud = lineIcon("Cloud", "M12 13v8M4 14.9A7 7 0 1 1 15.7 8h1.8a4.5 4.5 0 0 1 2.5 8.2M8 17l4 -4l4 4")
    val Shield = lineIcon("Shield", "M12 22s8 -4 8 -10V5l-8 -3l-8 3v7c0 6 8 10 8 10z")
    val Book = lineIcon("Book", "M5 5h6a2 2 0 0 1 2 2v12a2 2 0 0 0 -2 -2H5zM19 5h-4a2 2 0 0 0 -2 2v12a2 2 0 0 1 2 -2h4z")
    val Grip = lineIcon(
        "Grip",
        "M7.8 7a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0z", "M13.8 7a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0z",
        "M7.8 12a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0z", "M13.8 12a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0z",
        "M7.8 17a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0z", "M13.8 17a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0z",
    )
    val Trash = lineIcon("Trash", "M4 7h16M10 11v6M14 11v6M6 7l1 12a2 2 0 0 0 2 2h6a2 2 0 0 0 2 -2l1 -12M9 7V5a1 1 0 0 1 1 -1h4a1 1 0 0 1 1 1v2")
    val Pencil = lineIcon("Pencil", "M4 20l1 -4l10.5 -10.5a2.1 2.1 0 0 1 3 3l-10.5 10.5z")
    val Download = lineIcon("Download", "M12 4v11M7.5 10.5l4.5 4.5l4.5 -4.5M5 20h14")
    val Upload = lineIcon("Upload", "M12 15v-11M7.5 8.5l4.5 -4.5l4.5 4.5M5 20h14")
}

// ---------------- Currencies ----------------

/** "US$1 = ₫26,930", written the way round so the number is at least 1. */
fun rateText(rate: Double, from: String, to: String): String {
    val a = com.thangkieu.purrse.core.Currencies.of(from)
    val b = com.thangkieu.purrse.core.Currencies.of(to)
    fun num(x: Double) = if (x >= 100) String.format(java.util.Locale.ENGLISH, "%,.0f", x) else String.format(java.util.Locale.ENGLISH, "%,.4f", x).trimEnd('0').trimEnd('.')
    return if (rate >= 1) "${a.symbol}1 = ${b.symbol}${num(rate)}" else "${b.symbol}1 = ${a.symbol}${num(1 / rate)}"
}

/**
 * For a move between two currencies: what arrived. It starts at today's rate between the two accounts'
 * currencies, worked out from MAS's SGD rates, and can be changed to what actually arrived.
 */
@Composable
fun ReceivedField(s: Store, sent: Long?, from: String, to: String, value: String, onChange: (String) -> Unit) {
    val rates = s.settings.rates
    val today = com.thangkieu.purrse.core.Currencies.rate(rates, from, to)
    val guess = sent?.let { com.thangkieu.purrse.core.Currencies.convert(rates, it, from, to) }
    AmountField(value, onChange, label = "Amount received (${com.thangkieu.purrse.core.Currencies.of(to).symbol})")
    val typed = Money.parse(value)
    Muted(
        when {
            today == null -> "No rate for ${com.thangkieu.purrse.core.Currencies.of(if (com.thangkieu.purrse.core.Currencies.sgdPerUnit(rates, from) == null) from else to).name} yet. Type what arrived."
            typed != null && sent != null && sent > 0 -> "This move: ${rateText(typed.toDouble() / sent, from, to)}. Today's rate: ${rateText(today, from, to)}."
            guess != null -> "At today's rate, ${Money.format(guess, to)} arrives. Change it to what actually arrived."
            else -> "Today's rate: ${rateText(today, from, to)}."
        },
    )
}

/** What to save as the amount received: what was typed, or today's rate when nothing was. */
fun receivedAmount(s: Store, sent: Long, from: String, to: String, typed: String): Long? =
    if (from == to) null else Money.parse(typed) ?: com.thangkieu.purrse.core.Currencies.convert(s.settings.rates, sent, from, to)

/** "about S$12,456" for an amount in another currency, or "no rate yet". */
fun aboutSgd(s: Store, cents: Long, code: String): String {
    val v = com.thangkieu.purrse.core.Currencies.convert(s.settings.rates, cents, code, com.thangkieu.purrse.core.Currencies.SGD)
    return if (v == null) "No ${code} rate yet" else "about ${Money.short((v + 50) / 100 * 100)}"
}

/** Settings > Exchange rates: MAS's daily SGD rates, how fresh they are, and the credit MAS's licence asks for. */
@Composable
fun RatesScreen(repo: Repo, s: Store, nav: Nav, toast: (String) -> Unit) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<com.thangkieu.purrse.core.Currency?>(null) }
    val rates = s.settings.rates
    Scaffold(topBar = { BackBar("Exchange rates", nav) }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Get rates every day", style = MaterialTheme.typography.bodyLarge)
                            Muted("Once a day, MAS's rates through Frankfurter. Purrse asks only for these currencies, and sends nothing about your money.")
                        }
                        HGap(8.dp)
                        androidx.compose.material3.Switch(s.settings.fetchRates, { v -> repo.launchUpdate { st -> st.copy(settings = st.settings.copy(fetchRates = v)) } })
                    }
                    Gap(8.dp)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Muted(s.settings.ratesAt?.let { "Updated ${whenText(it).replaceFirstChar { c -> c.lowercase() }}" } ?: "Not fetched yet", Modifier.weight(1f))
                        androidx.compose.material3.FilledTonalButton(enabled = !busy, onClick = {
                            busy = true
                            scope.launch {
                                val err = com.thangkieu.purrse.data.Rates.update(context, force = true)
                                busy = false
                                toast(err ?: "Rates updated")
                            }
                        }, shapes = ButtonDefaults.shapes()) { Text(if (busy) "Updating…" else "Update now") }
                    }
                }
            }
            item { Text("In SGD", style = MaterialTheme.typography.titleMedium) }
            item {
                SectionCard {
                    com.thangkieu.purrse.core.Currencies.foreign.forEachIndexed { i, c ->
                        if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        val r = rates[c.code]
                        Row(Modifier.fillMaxWidth().clickable { editing = c }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainer), contentAlignment = Alignment.Center) {
                                Text(c.symbol, style = MaterialTheme.typography.labelMedium)
                            }
                            HGap()
                            Column(Modifier.weight(1f)) {
                                Text(c.code, style = MaterialTheme.typography.bodyLarge)
                                Muted("${String.format(java.util.Locale.ENGLISH, "%,d", c.unit)} ${c.name}")
                            }
                            Text(r?.let { "S$" + String.format(java.util.Locale.ENGLISH, "%.4f", it * c.unit) } ?: "No rate yet", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            item {
                val usd = com.thangkieu.purrse.core.Currencies.rate(rates, "USD", "VND")
                val myr = com.thangkieu.purrse.core.Currencies.rate(rates, "MYR", "VND")
                val cny = com.thangkieu.purrse.core.Currencies.rate(rates, "USD", "CNY")
                val examples = listOfNotNull(usd?.let { rateText(it, "USD", "VND") }, myr?.let { rateText(it, "MYR", "VND") }, cny?.let { rateText(it, "USD", "CNY") })
                if (examples.isNotEmpty()) Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text("Between two other currencies", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Muted("Purrse works it out from the SGD rates: " + examples.joinToString(" · "))
                    }
                }
            }
            item { Muted("If Purrse can't get new rates, it keeps using the last ones. Tap a rate to type your own; the next daily update replaces it.") }
            item {
                val uri = androidx.compose.ui.platform.LocalUriHandler.current
                Column {
                    Muted("Exchange rates from the Monetary Authority of Singapore, through Frankfurter, made available under MAS's Terms of Use of Datasets. MAS does not endorse Purrse.")
                    TextButton(onClick = { runCatching { uri.openUri(com.thangkieu.purrse.data.Rates.LICENCE) } }) { Text("MAS's Terms of Use of Datasets") }
                }
            }
        }
    }
    editing?.let { c ->
        var text by remember(c) { mutableStateOf(rates[c.code]?.let { String.format(java.util.Locale.ENGLISH, "%.6f", it * c.unit) } ?: "") }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("${String.format(java.util.Locale.ENGLISH, "%,d", c.unit)} ${c.code} in SGD") },
            text = { Field(text, { v -> text = v.filter { it.isDigit() || it == '.' } }, "S$", keyboard = androidx.compose.ui.text.input.KeyboardType.Decimal) },
            confirmButton = {
                TextButton(enabled = text.toDoubleOrNull()?.let { it > 0 } == true, onClick = {
                    val v = text.toDouble() / c.unit
                    repo.launchUpdate { st -> st.copy(settings = st.settings.copy(rates = st.settings.rates + (c.code to v))) }
                    editing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } },
        )
    }
}
