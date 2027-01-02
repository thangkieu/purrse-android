@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package com.thangkieu.purrse.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thangkieu.purrse.alerts.AlertListener
import com.thangkieu.purrse.core.AlertReader
import com.thangkieu.purrse.core.Direction
import com.thangkieu.purrse.core.Money
import com.thangkieu.purrse.core.format
import com.thangkieu.purrse.core.PendingAlert
import com.thangkieu.purrse.core.Reading
import com.thangkieu.purrse.core.Store
import com.thangkieu.purrse.data.Repo

fun directionText(d: Direction) = when (d) {
    Direction.SPENT -> "spent"
    Direction.RECEIVED -> "money in"
    Direction.MOVED_OUT -> "moved out"
}

@Composable
fun InboxScreen(repo: Repo, s: Store, nav: Nav) {
    var pasting by remember { mutableStateOf(false) }
    Scaffold(topBar = { BackBar("Alerts to check", nav) { TextButton(onClick = { pasting = true }) { Text("Paste") } } }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (s.inbox.isEmpty()) item {
                SectionCard {
                    Text("All caught up.")
                    Muted("New alerts Purrse isn't sure about land here. Teach a parser once and Purrse reads the next ones by itself.")
                }
            }
            items(s.inbox.sortedByDescending { it.time }, key = { it.id }) { a -> InboxCard(repo, s, a, nav) }
        }
    }
    if (pasting) PasteDialog { pasting = false }
}

@Composable
private fun InboxCard(repo: Repo, s: Store, a: PendingAlert, nav: Nav) {
    val g = a.guess
    SectionCard {
        Muted("${a.appLabel} · ${whenText(a.time)}")
        Gap(6.dp)
        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
            Text(a.text, Modifier.padding(12.dp).fillMaxWidth(), style = MaterialTheme.typography.bodyMedium)
        }
        Gap(8.dp)
        if (g != null) {
            val acc = repo.ledger.accountFor(s, g.last4, null)
            Text(
                "Purrse's guess: ${if (g.currency != null) Money.format(g.amount, g.currency) else Money.format(g.amount)} ${directionText(g.direction)}" +
                    (if (g.merchant.isNotEmpty()) " at ${g.merchant}" else "") +
                    (g.last4?.let { " · ··$it" } ?: "") + (acc?.let { " (${accountName(s, it)})" } ?: ""),
                style = MaterialTheme.typography.bodyLarge,
            )
            Muted("It's only a guess. Teach a parser to have Purrse read the next ones for sure.")
        } else Muted("Purrse couldn't find an amount. Teach it, or remove it if it isn't a transaction.")
        Gap(8.dp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { nav.push(Screen.Teach(a.id)) }, shapes = ButtonDefaults.shapes()) { Text("Teach a parser") }
            if (g != null && repo.ledger.accountFor(s, g.last4, null) != null) FilledTonalButton(onClick = {
                repo.launchUpdate { st ->
                    val r = if (g.currency != null) Reading(0, g.direction, g.merchant, g.last4, null, chargedAmount = g.amount, chargedCurrency = g.currency)
                    else Reading(g.amount, g.direction, g.merchant, g.last4, null)
                    repo.ledger.ingest(st.copy(inbox = st.inbox.filter { it.id != a.id }), r, a.time, "From a ${a.appLabel} alert, as guessed", AlertReader.normalize(a.text), Repo::newId).store
                }
            }, shapes = ButtonDefaults.shapes()) { Text("Add as guessed") }
            TextButton(onClick = { repo.launchUpdate { st -> st.copy(inbox = st.inbox.filter { it.id != a.id }) } }) { Text("Not a transaction") }
        }
    }
}

@Composable
fun PasteDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Paste an alert") },
        text = {
            Column {
                Muted("Copy a bank alert from an SMS, email or notification and paste it here. Purrse reads it the same way.")
                Gap(8.dp)
                OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), minLines = 4)
            }
        },
        confirmButton = { TextButton(onClick = { if (text.isNotBlank()) AlertListener.paste(context, text); onClose() }) { Text("Read it") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
    )
}

/** The parts of an alert to tag. Charged is the amount of a charge in another currency, with its currency. */
private enum class Role(val label: String, val about: String) {
    AMOUNT("Amount", "What left or came into the account"),
    CHARGED("Charged", "The amount in another currency"),
    SHOP("From / shop", "Who paid you, or where you paid"),
    CARD("Card digits", "The last 4 digits of your card or account"),
}

@Composable
private fun roleColor(r: Role?): androidx.compose.ui.graphics.Color = when (r) {
    Role.AMOUNT -> MaterialTheme.colorScheme.primary
    Role.CHARGED -> androidx.compose.ui.graphics.Color(0xFF7A4FB5)
    Role.SHOP -> androidx.compose.ui.graphics.Color(0xFFB5501F)
    Role.CARD -> androidx.compose.ui.graphics.Color(0xFF55504A)
    null -> MaterialTheme.colorScheme.surfaceContainerHigh
}

/**
 * Teach a wording: tap a word and say what it is (the amount, the shop, the card digits). Purrse turns the rest
 * into a pattern, checks that it reads the example back, and reads the next alerts with the same wording by itself.
 */
@Composable
fun TeachScreen(repo: Repo, s: Store, nav: Nav, alertId: String?, patternId: String? = null) {
    val a = alertId?.let { id -> s.inbox.firstOrNull { it.id == id } }
    val editing = patternId?.let { id -> s.patterns.firstOrNull { it.id == id } }
    if (a == null && editing == null) { androidx.compose.runtime.LaunchedEffect(Unit) { nav.back() }; return }
    val text = a?.text ?: editing!!.example
    val app = a?.app ?: editing!!.app
    val tokens = remember(text) { AlertReader.tokens(AlertReader.normalize(text)) }
    var spans by remember {
        mutableStateOf(buildMap<Role, IntRange> {
            editing?.amountSpan?.takeIf { it.size == 2 }?.let { put(Role.AMOUNT, it[0]..it[1]) }
            editing?.shopSpan?.takeIf { it.size == 2 }?.let { put(Role.SHOP, it[0]..it[1]) }
            editing?.cardSpan?.takeIf { it.size == 2 }?.let { put(Role.CARD, it[0]..it[1]) }
            editing?.chargedSpan?.takeIf { it.size == 2 }?.let { put(Role.CHARGED, it[0]..it[1]) }
        })
    }
    var direction by remember { mutableStateOf(editing?.direction ?: a?.guess?.direction ?: Direction.SPENT) }
    var account by remember { mutableStateOf(editing?.accountId) }
    var category by remember { mutableStateOf(editing?.categoryId) }
    var linkTo by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var picking by remember { mutableStateOf<Int?>(null) }

    fun roleAt(i: Int) = spans.entries.firstOrNull { i in it.value }?.key

    /** Give word [i] the part [role], or take it out of its part when [role] is null. */
    fun assign(i: Int, role: Role?) {
        val was = roleAt(i)
        var next = spans
        if (was != null) {
            val r = next.getValue(was)
            val shrunk = when {
                r.first == r.last -> null
                i == r.first -> (r.first + 1)..r.last
                i == r.last -> r.first..(r.last - 1)
                else -> null
            }
            next = if (shrunk == null) next - was else next + (was to shrunk)
        }
        if (role != null) {
            val cur = next[role]
            // Words next to each other join one part, like a shop name of two words.
            val range = if (cur != null && (i == cur.first - 1 || i == cur.last + 1)) minOf(cur.first, i)..maxOf(cur.last, i) else i..i
            val clash = next.filterKeys { it != role }.values.any { r -> range.first <= r.last && r.first <= range.last }
            if (clash) { error = "That word is already part of another tag."; return }
            next = next + (role to range)
        }
        error = null
        spans = next
    }

    val pattern = if (spans[Role.AMOUNT] == null && spans[Role.CHARGED] == null) null else
        AlertReader.teach(editing?.id ?: Repo.newId(), app, text, spans[Role.AMOUNT], spans[Role.SHOP], spans[Role.CARD], direction, account,
            editing?.created ?: System.currentTimeMillis(), category.takeIf { direction == Direction.SPENT }, spans[Role.CHARGED])
    val reading = pattern?.let { AlertReader.read(text, app, listOf(it)) }
    val accId = reading?.let { repo.ledger.accountFor(s, it.last4, account) }
    val unknownCard = reading?.last4?.takeIf { l4 -> s.accounts.none { l4 in it.last4 } }
    val canSave = reading != null && (spans[Role.CARD] != null || account != null)

    val save: () -> Unit = save@{
        val p = pattern ?: return@save
        repo.launchUpdate { st0 ->
            var st = st0
            if (unknownCard != null && linkTo != null) {
                st = st.copy(accounts = st.accounts.map { if (it.id == linkTo) it.copy(last4 = (it.last4 + unknownCard).distinct()) else it })
            }
            st = st.copy(patterns = if (editing != null) st.patterns.map { if (it.id == p.id) p else it } else st.patterns + p)
            // Read every waiting alert again with the new wording, this one included.
            val waiting = st.inbox
            st = st.copy(inbox = emptyList())
            waiting.forEach { w ->
                st = AlertListener.ingest(st, repo, w.app, w.appLabel, w.text, w.time, w.guess)
            }
            st
        }
        nav.back()
    }

    Scaffold(
        topBar = { BackBar(if (editing != null) "Edit parser" else "Teach a parser", nav) },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                Column {
                    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Row(
                        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(onClick = { spans = emptyMap(); error = null }, Modifier.weight(1f), shapes = ButtonDefaults.shapes()) { Text("Start over") }
                        Button(onClick = save, Modifier.weight(1.6f), enabled = canSave, shapes = ButtonDefaults.shapes()) {
                            androidx.compose.material3.Icon(LineIcons.Check, null, Modifier.size(18.dp)); HGap(6.dp)
                            Text(if (editing != null) "Save changes" else "Save")
                        }
                    }
                }
            }
        },
    ) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp)) {
            Muted(if (a != null) "${a.appLabel} · ${whenText(a.time)}" else "${s.settings.seenApps[app] ?: app.ifEmpty { "Any app" }} · the alert it was taught with")
            if (editing != null && editing.amountSpan == null) { Gap(4.dp); Muted("This parser was saved before Purrse kept which words you picked. Pick them again.") }
            Gap()
            Text("1. Tap a word to say what it is", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Gap(8.dp)
            SectionCard {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    tokens.forEachIndexed { i, w ->
                        val r = roleAt(i)
                        val first = r != null && spans.getValue(r).first == i
                        Column(Modifier.align(androidx.compose.ui.Alignment.Bottom)) {
                            if (first) Text(
                                r!!.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold,
                                color = roleColor(r), modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
                            )
                            Surface(
                                onClick = { picking = i }, shape = RoundedCornerShape(8.dp), color = roleColor(r),
                                contentColor = if (r == null) MaterialTheme.colorScheme.onSurface else androidx.compose.ui.graphics.Color.White,
                            ) { Text(w, Modifier.padding(horizontal = 7.dp, vertical = 2.dp), style = MaterialTheme.typography.bodyMedium) }
                        }
                    }
                }
                if (spans.isEmpty()) { Gap(8.dp); Muted("Start with the amount. For a charge in another currency, tag what the shop charged as Charged.") }
            }
            error?.let { Gap(6.dp); Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

            Gap(20.dp)
            Text("2. This alert is money…", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Gap(8.dp)
            Segmented(listOf(Direction.SPENT to "Spent", Direction.RECEIVED to "Coming in", Direction.MOVED_OUT to "Moved out"), direction, { direction = it })
            if (spans[Role.CARD] == null) {
                Label("Which account is it for?")
                Muted("This alert has no card digits, so Purrse uses this account for it.")
                Gap(4.dp)
                PickField("Account", accountPicks(s), account, { account = it })
            }
            if (unknownCard != null) {
                Label("Card ··$unknownCard isn't linked yet")
                PickField("Link it to", accountPicks(s), linkTo, { linkTo = it })
            }
            if (direction == Direction.SPENT) {
                Label("Category for every alert like this (optional)")
                Muted("Leave it on From the shop and Purrse learns each shop's category from your fixes.")
                Gap(4.dp)
                PickField("Category", listOf(Pick<String?>(null, "From the shop")) + categoryPicks(s).map { Pick<String?>(it.value, it.label, it.icon, it.color) }, category, { category = it })
            }

            Gap(20.dp)
            Text("3. Check it reads right", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Gap(8.dp)
            SectionCard {
                when {
                    spans[Role.AMOUNT] == null && spans[Role.CHARGED] == null -> Muted("Tag the amount first, then this shows what Purrse would add.")
                    reading == null -> Text("Those words don't make a pattern that reads this alert back. Try picking just the number, or fewer words.", color = MaterialTheme.colorScheme.error)
                    else -> {
                        val acc = linkTo ?: accId
                        val foreign = repo.ledger.foreignOf(s, reading, acc)
                        val amountText = when {
                            reading.chargedAmount != null && reading.chargedCurrency != null && foreign?.charged != null ->
                                "about ${Money.format(foreign.amount, repo.ledger.currencyOf(s, acc))}"
                            reading.chargedAmount != null && reading.chargedCurrency != null -> "Worked out from the charge"
                            else -> Money.format(reading.amount, repo.ledger.currencyOf(s, acc))
                        }
                        val rows = listOf(
                            "Type" to when (reading.direction) { Direction.SPENT -> "Expense"; Direction.RECEIVED -> "Money in"; Direction.MOVED_OUT -> "Moved out" },
                            "Amount" to amountText,
                            (if (reading.direction == Direction.SPENT) "Shop" else "From") to reading.merchant.ifEmpty { "Not tagged" },
                            "Account" to (acc?.let { accountName(s, it) + (reading.last4?.let { l -> " · $l" } ?: "") } ?: "Not known yet"),
                            "Charged" to (if (reading.chargedAmount != null && reading.chargedCurrency != null) Money.format(reading.chargedAmount, reading.chargedCurrency) else "Not needed"),
                        )
                        rows.forEachIndexed { k, (label, value) ->
                            if (k > 0) androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                                val quiet = value == "Not needed" || value == "Not tagged" || value == "Not known yet"
                                Text(
                                    value, fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                    color = if (quiet) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(2f),
                                )
                            }
                        }
                    }
                }
            }
            Gap(24.dp)
        }
    }

    picking?.let { i ->
        val now = roleAt(i)
        ModalBottomSheet(
            onDismissRequest = { picking = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
                Text("\u201C${tokens[i]}\u201D is the…", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Gap(8.dp)
                (Role.entries.map<Role, Role?> { it } + listOf(null)).forEach { r ->
                    Surface(onClick = { assign(i, r); picking = null }, color = androidx.compose.ui.graphics.Color.Transparent, shape = RoundedCornerShape(12.dp)) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            androidx.compose.foundation.layout.Box(
                                Modifier.size(18.dp).background(if (r == null) androidx.compose.ui.graphics.Color(0xFFA8A29B) else roleColor(r), androidx.compose.foundation.shape.CircleShape),
                            )
                            HGap(16.dp)
                            Column(Modifier.weight(1f)) {
                                Text(r?.label ?: "Not needed", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Muted(r?.about ?: "Clear this word")
                            }
                            if (r == now) androidx.compose.material3.Icon(LineIcons.Check, "Picked", Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
