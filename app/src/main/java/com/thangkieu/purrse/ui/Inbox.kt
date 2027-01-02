@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package com.thangkieu.purrse.ui

import androidx.compose.foundation.layout.Arrangement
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
private enum class Role(val label: String) { AMOUNT("Amount"), CHARGED("Charged"), SHOP("Shop or name"), CARD("Card digits") }

/**
 * Teach a wording: tap the words that are the amount, then the shop, then the card digits. Purrse turns the rest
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
    var role by remember { mutableStateOf(Role.AMOUNT) }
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

    fun tap(i: Int) {
        val cur = spans[role]
        val next = when {
            cur == null -> i..i
            i in cur -> i..i
            else -> minOf(cur.first, i)..maxOf(cur.last, i)
        }
        // A word can only belong to one part.
        val clash = spans.filterKeys { it != role }.values.any { r -> next.first <= r.last && r.first <= next.last }
        if (clash) { error = "That word is already part of another gap."; return }
        error = null
        spans = spans + (role to next)
        if ((role == Role.AMOUNT || role == Role.CHARGED) && cur == null) role = Role.SHOP
    }

    val pattern = if (spans[Role.AMOUNT] == null && spans[Role.CHARGED] == null) null else
        AlertReader.teach(editing?.id ?: Repo.newId(), app, text, spans[Role.AMOUNT], spans[Role.SHOP], spans[Role.CARD], direction, account,
            editing?.created ?: System.currentTimeMillis(), category.takeIf { direction == Direction.SPENT }, spans[Role.CHARGED])
    val reading = pattern?.let { AlertReader.read(text, app, listOf(it)) }
    val accId = reading?.let { repo.ledger.accountFor(s, it.last4, account) }
    val unknownCard = reading?.last4?.takeIf { l4 -> s.accounts.none { l4 in it.last4 } }

    Scaffold(topBar = { BackBar(if (editing != null) "Edit parser" else "Teach a parser", nav) }) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp)) {
            Muted(if (a != null) "${a.appLabel} · ${whenText(a.time)}" else "${s.settings.seenApps[app] ?: app.ifEmpty { "Any app" }} · the alert it was taught with")
            if (editing != null && editing.amountSpan == null) { Gap(4.dp); Muted("This parser was saved before Purrse kept which words you picked. Pick them again.") }
            Gap(8.dp)
            Text("Tap the words that are the…", style = MaterialTheme.typography.titleMedium)
            Gap(8.dp)
            Segmented(Role.entries.map { it to it.label }, role, { role = it })
            Gap()
            SectionCard {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    tokens.forEachIndexed { i, w ->
                        val r = spans.entries.firstOrNull { i in it.value }?.key
                        val color = when (r) {
                            Role.AMOUNT -> MaterialTheme.colorScheme.primary
                            Role.CHARGED -> androidx.compose.ui.graphics.Color(0xFF7A4FB5)
                            Role.SHOP -> MaterialTheme.colorScheme.tertiary
                            Role.CARD -> MaterialTheme.colorScheme.secondary
                            null -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                        Surface(
                            onClick = { tap(i) }, shape = RoundedCornerShape(10.dp), color = color,
                            contentColor = if (r == null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surface,
                        ) { Text(w, Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) }
                    }
                }
            }
            error?.let { Gap(6.dp); Text(it, color = MaterialTheme.colorScheme.error) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Role.entries.filter { it in spans }.forEach { r -> TextButton(onClick = { spans = spans - r }) { Text("Clear ${r.label.lowercase()}") } }
            }
            Label("This alert is money…")
            Segmented(listOf(Direction.SPENT to "Spent", Direction.RECEIVED to "Coming in", Direction.MOVED_OUT to "Moved out"), direction, { direction = it })
            if (spans[Role.CARD] == null) {
                Label("Which account is it for?")
                Muted("This notification has no card digits, so Purrse uses this account for it.")
                Gap(4.dp)
                PickField("Account", accountPicks(s), account, { account = it })
            }
            if (unknownCard != null) {
                Label("Card ··$unknownCard isn't linked yet")
                PickField("Link it to", accountPicks(s), linkTo, { linkTo = it })
            }
            if (direction == Direction.SPENT) {
                Label("Category for every notification like this (optional)")
                Muted("Leave it on From the shop and Purrse learns each shop's category from your fixes.")
                Gap(4.dp)
                PickField("Category", listOf(Pick<String?>(null, "From the shop")) + categoryPicks(s).map { Pick<String?>(it.value, it.label, it.icon, it.color) }, category, { category = it })
            }
            Gap()
            SectionCard {
                when {
                    spans[Role.AMOUNT] == null && spans[Role.CHARGED] == null ->
                        Muted("Start with the amount. For a charge in another currency, tag what the shop charged as Charged, with its currency.")
                    reading == null -> Text("Those words don't make a pattern that reads this alert back. Try picking just the number, or fewer words.", color = MaterialTheme.colorScheme.error)
                    else -> {
                        Text("Reads as", style = MaterialTheme.typography.labelLarge)
                        val foreign = repo.ledger.foreignOf(s, reading, linkTo ?: accId)
                        val amountText = when {
                            reading.chargedAmount != null && reading.chargedCurrency != null && foreign?.charged != null ->
                                "${Money.format(reading.chargedAmount, reading.chargedCurrency)} charged, about ${Money.format(foreign.amount, repo.ledger.currencyOf(s, linkTo ?: accId))}"
                            reading.chargedAmount != null && reading.chargedCurrency != null -> Money.format(reading.chargedAmount, reading.chargedCurrency)
                            else -> Money.format(reading.amount)
                        }
                        Text(
                            "$amountText ${directionText(reading.direction)}" + (if (reading.merchant.isNotEmpty()) " at ${reading.merchant}" else "") +
                                (reading.last4?.let { " · ··$it" } ?: ""),
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                        )
                        Muted("Account: " + ((linkTo ?: accId)?.let { accountName(s, it) } ?: "not known yet"))
                    }
                }
            }
            Gap()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { spans = emptyMap(); role = Role.AMOUNT }, shapes = ButtonDefaults.shapes()) { Text("Start over") }
                Button(
                    onClick = {
                        val p = pattern ?: return@Button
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
                    },
                    enabled = reading != null && (spans[Role.CARD] != null || account != null),
                    shapes = ButtonDefaults.shapes(),
                ) { Text(if (editing != null) "Save changes" else "Save parser") }
            }
        }
    }
}
