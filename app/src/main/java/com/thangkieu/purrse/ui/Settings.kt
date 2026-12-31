@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.thangkieu.purrse.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.thangkieu.purrse.alerts.AlertListener
import com.thangkieu.purrse.core.Account
import com.thangkieu.purrse.core.AccountType
import com.thangkieu.purrse.core.Category
import com.thangkieu.purrse.core.Defaults
import com.thangkieu.purrse.core.Frequency
import com.thangkieu.purrse.core.Goal
import com.thangkieu.purrse.core.GoalKind
import com.thangkieu.purrse.core.Money
import com.thangkieu.purrse.core.PlannedMove
import com.thangkieu.purrse.core.Repeat
import com.thangkieu.purrse.core.Store
import com.thangkieu.purrse.core.Tx
import com.thangkieu.purrse.core.TxKind
import com.thangkieu.purrse.data.Repo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Date

@Composable
private fun NavRow(title: String, sub: String? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (sub != null) Muted(sub)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun InnerScreen(title: String, nav: Nav, fab: (@Composable () -> Unit)? = null, actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {}, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Scaffold(topBar = { BackBar(title, nav, actions) }, floatingActionButton = { fab?.invoke() }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            content()
        }
    }
}

@Composable
private fun AddFab(label: String, onClick: () -> Unit) {
    androidx.compose.material3.ExtendedFloatingActionButton(onClick = onClick, icon = { Icon(Icons.Filled.Add, null) }, text = { Text(label) })
}

// ---------------- Settings home ----------------

@Composable
fun SettingsScreen(repo: Repo, s: Store, nav: Nav) {
    val context = LocalContext.current
    var access by remember { mutableStateOf(AlertListener.hasAccess(context)) }
    LifecycleResumeEffect(Unit) { access = AlertListener.hasAccess(context); onPauseOrDispose {} }
    InnerScreen("Settings", nav) {
        SectionCard(title = "Set up once") {
            NavRow("Accounts and cards", "${s.accounts.size} · job, limit, card digits") { nav.push(Screen.Accounts) }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            NavRow("Categories", "${s.categories.size} · add, rename, recolour, merge") { nav.push(Screen.Categories) }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            NavRow("Repeats", "${s.repeats.size} · monthly or yearly payments") { nav.push(Screen.Repeats) }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            NavRow("Monthly plan", "${s.plan.size} · salary and usual moves") { nav.push(Screen.Plan) }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            NavRow("Goals and caps", "${s.goals.size}") { nav.push(Screen.Goals) }
        }
        SectionCard(title = "Reading alerts") {
            NavRow("Notification access", if (access) "On" else "Off · Purrse can't read alerts") { nav.push(Screen.Alerts) }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            NavRow("Bank apps", "${s.settings.alertApps.size} picked") { nav.push(Screen.Alerts) }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            NavRow("Learned wordings", "${s.patterns.size}") { nav.push(Screen.Patterns) }
        }
        SectionCard(title = "Your data") {
            InfoRow("Stored", "On this phone only")
            InfoRow("Last backup", s.settings.lastBackup?.let { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it)) } ?: "Never")
            NavRow("Backup, restore and export") { nav.push(Screen.Data) }
            Muted("No bank logins. Purrse only reads the alerts your banks already send.")
        }
        Credit()
    }
}

@Composable
fun Credit() {
    val text = buildAnnotatedString {
        append("Made with ❤️ by ")
        withLink(LinkAnnotation.Url("https://me.purrspective.uk", TextLinkStyles(SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)))) {
            append("thangkieu")
        }
        append(" in Singapore")
    }
    Text(text, Modifier.fillMaxWidth().padding(vertical = 16.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

// ---------------- Accounts ----------------

@Composable
fun AccountsSettings(s: Store, nav: Nav) {
    InnerScreen("Accounts and cards", nav, fab = { AddFab("Add account") { nav.push(Screen.AccountEdit(null)) } }) {
        if (s.accounts.isEmpty()) Muted("No accounts yet. Add each bank account, credit card, cash and investment account you want to follow.")
        s.accounts.sortedBy { it.order }.forEach { a ->
            SectionCard {
                Row(Modifier.fillMaxWidth().clickable { nav.push(Screen.AccountEdit(a.id)) }, verticalAlignment = Alignment.CenterVertically) {
                    Avatar(a.name, parseColor(a.color))
                    HGap()
                    Column(Modifier.weight(1f)) {
                        Text(a.name, style = MaterialTheme.typography.bodyLarge)
                        Muted(listOfNotNull(typeLabel(a.type), a.job.ifEmpty { null }, a.last4.takeIf { it.isNotEmpty() }?.joinToString { "··$it" },
                            if (!a.sendsAlerts) "no alerts" else null).joinToString(" · "))
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
                }
            }
        }
    }
}

@Composable
fun AccountEditScreen(repo: Repo, s: Store, nav: Nav, id: String?, onSaved: (() -> Unit)? = null) {
    val old = s.accounts.firstOrNull { it.id == id }
    var name by remember { mutableStateOf(old?.name ?: "") }
    var type by remember { mutableStateOf(old?.type ?: AccountType.BANK) }
    var job by remember { mutableStateOf(old?.job ?: "") }
    var color by remember { mutableStateOf(old?.color ?: Defaults.colors[s.accounts.size % Defaults.colors.size]) }
    var last4 by remember { mutableStateOf(old?.last4?.joinToString(", ") ?: "") }
    var billFrom by remember { mutableStateOf(old?.billFromId) }
    var limit by remember { mutableStateOf(old?.monthlyLimit?.let { Money.editText(it) } ?: "") }
    var meant by remember { mutableStateOf(old?.meantFor?.toSet() ?: emptySet()) }
    var alerts by remember { mutableStateOf(old?.sendsAlerts ?: true) }
    var opening by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    val digits = last4.split(',', ' ').map { it.trim() }.filter { it.length == 4 && it.all(Char::isDigit) }

    InnerScreen(if (old == null) "Add account" else "Edit account", nav, actions = {
        if (old != null) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, "Delete") }
    }) {
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Name, like UOB One") }, singleLine = true)
        Label("Kind")
        Segmented(AccountType.entries.map { it to typeLabel(it) }, type, { type = it; if (it == AccountType.INVEST) alerts = false })
        Label("Its job")
        PickChips(Defaults.jobs.map { it to it }, job, { job = it })
        OutlinedTextField(job, { job = it }, Modifier.fillMaxWidth(), label = { Text("Or in your words") }, singleLine = true)
        Label("Colour")
        ColorPicker(color) { color = it }
        Label("Last four digits of its cards or account number")
        OutlinedTextField(last4, { last4 = it }, Modifier.fillMaxWidth(), placeholder = { Text("4821, 0917") }, singleLine = true)
        Muted("Alerts with these digits are counted here. Separate several with commas.")
        if (type == AccountType.CARD) {
            Label("Bill paid from")
            PickChips(s.accounts.filter { it.id != id && it.type != AccountType.CARD }.map { it.id to it.name }, billFrom, { billFrom = it })
            Muted("Paying the card bill counts as a move between your accounts, not as spending.")
        }
        Label("Monthly spending limit (optional)")
        AmountField(limit, { limit = it }, label = "Limit (S$)")
        Label("Meant for (optional)")
        MultiChips(s.categories.sortedBy { it.order }.map { it.id to it.name }, meant) { c -> meant = if (c in meant) meant - c else meant + c }
        Muted("A payment in another category from this account shows under Needs you.")
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Sends alerts")
                Muted("Off for accounts like IBKR or SRS. You tick their planned moves by hand on Flows.")
            }
            Switch(alerts, { alerts = it })
        }
        if (old == null) {
            Label(if (type == AccountType.CARD) "What you owe now (optional)" else "Balance now (optional)")
            AmountField(opening, { opening = it }, label = "S$")
        }
        Button(
            onClick = {
                val acc = Account(
                    id = old?.id ?: Repo.newId(), name = name.trim(), type = type, job = job.trim(), color = color, last4 = digits,
                    billFromId = if (type == AccountType.CARD) billFrom else null, monthlyLimit = Money.parse(limit)?.takeIf { it > 0 },
                    meantFor = meant.toList(), sendsAlerts = alerts, order = old?.order ?: (s.accounts.maxOfOrNull { it.order } ?: -1) + 1,
                )
                val open = Money.parse(opening)?.takeIf { it > 0 }
                repo.launchUpdate { st ->
                    val accounts = if (old == null) st.accounts + acc else st.accounts.map { if (it.id == acc.id) acc else it }
                    val txs = if (open != null) st.txs + Tx(Repo.newId(), TxKind.OPENING, if (type == AccountType.CARD) -open else open, System.currentTimeMillis(), acc.id, merchant = "Starting balance", source = "Set when you added the account") else st.txs
                    st.copy(accounts = accounts, txs = txs)
                }
                if (onSaved != null) onSaved() else nav.back()
            },
            enabled = name.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            shapes = ButtonDefaults.shapes(),
        ) { Text("Save") }
    }
    if (confirmDelete && old != null) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete ${old.name}?") },
        text = { Text("Its spending and balance go too. Transfers to and from other accounts keep their other side.") },
        confirmButton = { TextButton(onClick = { repo.launchUpdate { repo.ledger.deleteAccount(it, old.id) }; confirmDelete = false; nav.back() }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
    )
}

// ---------------- Categories ----------------

@Composable
fun CategoriesScreen(repo: Repo, s: Store, nav: Nav) {
    var editing by remember { mutableStateOf<Category?>(null) }
    var deleting by remember { mutableStateOf<Category?>(null) }
    InnerScreen("Categories", nav, fab = { AddFab("Add category") { editing = Category("", "", Defaults.colors[s.categories.size % Defaults.colors.size], s.categories.size) } }) {
        SectionCard {
            s.categories.sortedBy { it.order }.forEachIndexed { i, c ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                val count = s.txs.count { it.categoryId == c.id }
                Row(Modifier.fillMaxWidth().clickable { editing = c }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Dot(parseColor(c.color), 14.dp)
                    HGap()
                    Column(Modifier.weight(1f)) {
                        Text(c.name)
                        Muted("$count transaction${if (count == 1) "" else "s"}")
                    }
                    IconButton(onClick = { deleting = c }) { Icon(Icons.Filled.Delete, "Delete ${c.name}") }
                }
            }
        }
        Muted("Tap a category to rename or recolour it. Deleting one lets you move its spending into another.")
    }
    editing?.let { c ->
        var name by remember(c) { mutableStateOf(c.name) }
        var color by remember(c) { mutableStateOf(c.color) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (c.id.isEmpty()) "New category" else "Edit category") },
            text = {
                Column {
                    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Name") }, singleLine = true)
                    Gap()
                    ColorPicker(color) { color = it }
                }
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = {
                    repo.launchUpdate { st ->
                        if (c.id.isEmpty()) st.copy(categories = st.categories + c.copy(id = Repo.newId(), name = name.trim(), color = color))
                        else st.copy(categories = st.categories.map { if (it.id == c.id) it.copy(name = name.trim(), color = color) else it })
                    }
                    editing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } },
        )
    }
    deleting?.let { c ->
        var into by remember(c) { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete ${c.name}?") },
            text = {
                Column {
                    Text("Move its spending, repeats and account links into:")
                    Gap(8.dp)
                    PickChips(listOf<Pair<String?, String>>(null to "No category") + s.categories.filter { it.id != c.id }.map { it.id to it.name }, into, { into = it })
                }
            },
            confirmButton = { TextButton(onClick = { repo.launchUpdate { repo.ledger.deleteCategory(it, c.id, into) }; deleting = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
}

// ---------------- Repeats ----------------

private val monthNames = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

@Composable
fun RepeatsScreen(repo: Repo, s: Store, nav: Nav) {
    val now = System.currentTimeMillis()
    val monthly = s.repeats.filter { it.frequency == Frequency.MONTHLY }.sumOf { it.amount }
    val yearly = s.repeats.filter { it.frequency == Frequency.YEARLY }.sumOf { it.amount }
    InnerScreen("Repeats", nav, fab = { AddFab("Set up a repeat") { nav.push(Screen.RepeatEdit(null)) } }) {
        Muted("Monthly or yearly. Set up once. On the day, Purrse adds it and lets you know. A bank alert for the same payment is merged into it.")
        if (s.repeats.isNotEmpty()) SectionCard(title = "${Money.short(monthly)}/mo · ${Money.short(yearly)}/yr") {
            s.repeats.sortedBy { repo.ledger.nextDue(it, now) }.forEachIndexed { i, r ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth().clickable { nav.push(Screen.RepeatEdit(r.id)) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(r.name)
                        val d = repo.ledger.nextDue(r, now)
                        Muted("${if (r.frequency == Frequency.MONTHLY) "Monthly" else "Yearly"} · next ${d.dayOfMonth} ${monthNames[d.monthValue - 1]}" + if (r.amountCanChange) " · amount can change" else "")
                    }
                    Text(Money.format(r.amount), fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
fun RepeatEditScreen(repo: Repo, s: Store, nav: Nav, id: String?) {
    val old = s.repeats.firstOrNull { it.id == id }
    var name by remember { mutableStateOf(old?.name ?: "") }
    var amount by remember { mutableStateOf(old?.amount?.let { Money.editText(it) } ?: "") }
    var freq by remember { mutableStateOf(old?.frequency ?: Frequency.MONTHLY) }
    var month by remember { mutableStateOf(old?.month ?: LocalDate.now().monthValue) }
    var day by remember { mutableStateOf(old?.day?.toString() ?: LocalDate.now().dayOfMonth.toString()) }
    var acc by remember { mutableStateOf(old?.accountId ?: s.accounts.firstOrNull()?.id) }
    var cat by remember { mutableStateOf(old?.categoryId ?: "bills") }
    var varies by remember { mutableStateOf(old?.amountCanChange ?: false) }
    val dayN = day.toIntOrNull()?.takeIf { it in 1..31 }
    InnerScreen(if (old == null) "Set up a repeat" else "Edit repeat", nav, actions = {
        if (old != null) IconButton(onClick = { repo.launchUpdate { st -> st.copy(repeats = st.repeats.filter { it.id != old.id }) }; nav.back() }) { Icon(Icons.Filled.Delete, "Delete") }
    }) {
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Name, like Singtel") }, singleLine = true)
        AmountField(amount, { amount = it })
        Label("How often")
        Segmented(listOf(Frequency.MONTHLY to "Monthly", Frequency.YEARLY to "Yearly"), freq, { freq = it })
        if (freq == Frequency.YEARLY) {
            Label("Month")
            PickChips((1..12).map { it to monthNames[it - 1] }, month, { month = it })
        }
        OutlinedTextField(day, { v -> day = v.filter(Char::isDigit).take(2) }, Modifier.fillMaxWidth(), label = { Text("Day of the month") }, singleLine = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
        Muted("In shorter months, 29 to 31 fall on the last day.")
        Label("Paid with")
        PickChips(s.accounts.map { it.id to it.name }, acc, { acc = it })
        Label("Category")
        PickChips(s.categories.sortedBy { it.order }.map { it.id to it.name }, cat, { cat = it })
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Amount can change")
                Muted(if (varies) "It's added marked \"Check amount\" until you confirm it." else "It's added as is.")
            }
            Switch(varies, { varies = it })
        }
        Button(
            onClick = {
                val a = Money.parse(amount) ?: return@Button
                val r = Repeat(old?.id ?: Repo.newId(), name.trim(), a, freq, dayN!!, month, acc, cat, varies, old?.lastAdded)
                repo.launchUpdate { st ->
                    if (old == null) st.copy(repeats = st.repeats + repo.ledger.newRepeat(r, System.currentTimeMillis()))
                    else st.copy(repeats = st.repeats.map { if (it.id == r.id) r else it })
                }
                nav.back()
            },
            enabled = name.isNotBlank() && Money.parse(amount) != null && dayN != null,
            modifier = Modifier.fillMaxWidth(),
            shapes = ButtonDefaults.shapes(),
        ) { Text("Save") }
        if (old == null) Muted("If the day has already passed this ${if (freq == Frequency.MONTHLY) "month" else "year"}, the first one is added next time.")
    }
}

// ---------------- Monthly plan ----------------

@Composable
fun PlanScreen(repo: Repo, s: Store, nav: Nav) {
    var editing by remember { mutableStateOf<PlannedMove?>(null) }
    InnerScreen("Monthly plan", nav, fab = { AddFab("Add a move") { editing = PlannedMove("", null, s.accounts.firstOrNull()?.id ?: "", 0, 25) } }) {
        Muted("Your salary and the moves you make every month. An alert that matches ticks it on Flows, or you tick it by hand.")
        SectionCard {
            if (s.plan.isEmpty()) Muted("Nothing planned yet.")
            s.plan.sortedBy { it.day }.forEachIndexed { i, m ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth().clickable { editing = m }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${m.fromId?.let { accountName(s, it) } ?: m.label.ifEmpty { "Salary" }} → ${accountName(s, m.toId)}")
                        Muted("Around the ${ordinal(m.day)}")
                    }
                    Text(Money.short(m.amount), fontWeight = FontWeight.Medium)
                }
            }
        }
    }
    editing?.let { m ->
        var from by remember(m) { mutableStateOf(m.fromId) }
        var to by remember(m) { mutableStateOf(m.toId) }
        var amount by remember(m) { mutableStateOf(if (m.amount > 0) Money.editText(m.amount) else "") }
        var day by remember(m) { mutableStateOf(m.day.toString()) }
        var label by remember(m) { mutableStateOf(m.label) }
        val accounts = s.accounts.map<Account, Pair<String?, String>> { it.id to it.name }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (m.id.isEmpty()) "Add a move" else "Edit move") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Label("From")
                    PickChips(listOf<Pair<String?, String>>(null to "Salary or outside") + accounts, from, { from = it })
                    Label("To")
                    PickChips(accounts.filter { it.first != from }, to, { to = it ?: "" })
                    AmountField(amount, { amount = it })
                    OutlinedTextField(day, { v -> day = v.filter(Char::isDigit).take(2) }, Modifier.fillMaxWidth(), label = { Text("Around which day") }, singleLine = true)
                    OutlinedTextField(label, { label = it }, Modifier.fillMaxWidth(), label = { Text("Name (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = to.isNotEmpty() && Money.parse(amount) != null && day.toIntOrNull() in 1..31,
                    onClick = {
                        val nm = PlannedMove(m.id.ifEmpty { Repo.newId() }, from, to, Money.parse(amount)!!, day.toInt(), label.trim())
                        repo.launchUpdate { st -> if (m.id.isEmpty()) st.copy(plan = st.plan + nm) else st.copy(plan = st.plan.map { if (it.id == nm.id) nm else it }) }
                        editing = null
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                Row {
                    if (m.id.isNotEmpty()) TextButton(onClick = { repo.launchUpdate { st -> st.copy(plan = st.plan.filter { it.id != m.id }) }; editing = null }) { Text("Delete") }
                    TextButton(onClick = { editing = null }) { Text("Cancel") }
                }
            },
        )
    }
}

// ---------------- Goals ----------------

@Composable
fun GoalsScreen(repo: Repo, s: Store, nav: Nav) {
    var editing by remember { mutableStateOf<Goal?>(null) }
    InnerScreen("Goals and caps", nav, fab = { AddFab("Add a goal") { editing = Goal("", "", s.accounts.firstOrNull()?.id ?: "", 0) } }) {
        Muted("A cap or a target for money going into an account, like the SRS yearly cap or a monthly IBKR buy.")
        SectionCard {
            if (s.goals.isEmpty()) Muted("No goals yet.")
            s.goals.forEachIndexed { i, g ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth().clickable { editing = g }.padding(vertical = 10.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(g.name)
                        Muted("${accountName(s, g.accountId)} · ${if (g.kind == GoalKind.YEARLY_CAP) "each year" else "each month"}")
                    }
                    Text(Money.short(g.amount), fontWeight = FontWeight.Medium)
                }
            }
        }
    }
    editing?.let { g ->
        var name by remember(g) { mutableStateOf(g.name) }
        var acc by remember(g) { mutableStateOf(g.accountId) }
        var amount by remember(g) { mutableStateOf(if (g.amount > 0) Money.editText(g.amount) else "") }
        var kind by remember(g) { mutableStateOf(g.kind) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (g.id.isEmpty()) "Add a goal" else "Edit goal") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Name, like SRS yearly cap") }, singleLine = true)
                    Label("Money going into")
                    PickChips(s.accounts.map { it.id to it.name }, acc, { acc = it })
                    AmountField(amount, { amount = it })
                    Label("Counted")
                    Segmented(listOf(GoalKind.YEARLY_CAP to "Each year", GoalKind.MONTHLY_TARGET to "Each month"), kind, { kind = it })
                }
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank() && acc.isNotEmpty() && Money.parse(amount) != null, onClick = {
                    val ng = Goal(g.id.ifEmpty { Repo.newId() }, name.trim(), acc, Money.parse(amount)!!, kind)
                    repo.launchUpdate { st -> if (g.id.isEmpty()) st.copy(goals = st.goals + ng) else st.copy(goals = st.goals.map { if (it.id == ng.id) ng else it }) }
                    editing = null
                }) { Text("Save") }
            },
            dismissButton = {
                Row {
                    if (g.id.isNotEmpty()) TextButton(onClick = { repo.launchUpdate { st -> st.copy(goals = st.goals.filter { it.id != g.id }) }; editing = null }) { Text("Delete") }
                    TextButton(onClick = { editing = null }) { Text("Cancel") }
                }
            },
        )
    }
}

// ---------------- Reading alerts ----------------

@Composable
fun AlertsSettings(repo: Repo, s: Store, nav: Nav) {
    val context = LocalContext.current
    var access by remember { mutableStateOf(AlertListener.hasAccess(context)) }
    var pasting by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) { access = AlertListener.hasAccess(context); onPauseOrDispose {} }
    InnerScreen("Reading alerts", nav) {
        SectionCard(title = "Notification access") {
            Text(if (access) "On. Purrse reads the bank apps you pick below." else "Off. Purrse can't read alerts yet.")
            Gap(8.dp)
            FilledTonalButton(onClick = { context.startActivity(Intent(AndroidSettings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }, shapes = ButtonDefaults.shapes()) { Text(if (access) "Open notification access" else "Turn it on") }
            if (!access) {
                Gap(8.dp)
                Muted("If Android says the setting is restricted (it does for apps installed from a file), open Purrse's App info, tap ⋮ at the top, choose Allow restricted settings, then come back.")
                TextButton(onClick = {
                    context.startActivity(Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
                }) { Text("Open App info") }
            }
        }
        SectionCard(title = "Bank apps") {
            val apps = (s.settings.seenApps.keys + s.settings.alertApps + s.settings.ignoredApps).distinct()
            if (apps.isEmpty()) Muted("Once an app posts a notification with an amount, it shows here. The first alert from each app also asks you in Alerts to check.")
            apps.forEach { pkg ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s.settings.seenApps[pkg] ?: pkg)
                        Muted(pkg)
                    }
                    Switch(pkg in s.settings.alertApps, { on ->
                        repo.launchUpdate { st ->
                            val set = st.settings
                            st.copy(settings = set.copy(
                                alertApps = if (on) (set.alertApps + pkg).distinct() else set.alertApps - pkg,
                                ignoredApps = if (on) set.ignoredApps - pkg else (set.ignoredApps + pkg).distinct(),
                            ))
                        }
                    })
                }
            }
        }
        SectionCard(title = "Merge duplicates") {
            Muted("The same amount from the same account within this time counts once, for banks that send both an app alert and an email.")
            Gap(8.dp)
            Segmented(listOf(2 to "2 min", 5 to "5 min", 10 to "10 min", 30 to "30 min"), s.settings.mergeMinutes, { m ->
                repo.launchUpdate { st -> st.copy(settings = st.settings.copy(mergeMinutes = m)) }
            })
        }
        SectionCard(title = "Try it") {
            Muted("Paste a bank alert from an SMS or email to test or teach a wording.")
            Gap(8.dp)
            FilledTonalButton(onClick = { pasting = true }, shapes = ButtonDefaults.shapes()) { Text("Paste an alert") }
        }
    }
    if (pasting) PasteDialog { pasting = false }
}

@Composable
fun PatternsScreen(repo: Repo, s: Store, nav: Nav) {
    InnerScreen("Learned wordings", nav) {
        if (s.patterns.isEmpty()) Muted("None yet. Teach one from Alerts to check.")
        s.patterns.forEach { p ->
            SectionCard(title = "${s.settings.seenApps[p.app] ?: if (p.app.isEmpty()) "Any app" else p.app} · ${directionText(p.direction)}", trailing = {
                IconButton(onClick = { repo.launchUpdate { st -> st.copy(patterns = st.patterns.filter { it.id != p.id }) } }) { Icon(Icons.Filled.Delete, "Delete") }
            }) {
                Text(p.example, style = MaterialTheme.typography.bodySmall)
                p.accountId?.let { Muted("Counted under ${accountName(s, it)}") }
            }
        }
    }
}

// ---------------- Data ----------------

@Composable
fun DataScreen(repo: Repo, s: Store, nav: Nav) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var pendingRestore by remember { mutableStateOf<Store?>(null) }
    var goBack by remember { mutableStateOf(false) }
    var csvMonth by remember { mutableStateOf(true) }

    val backup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(repo.encode(repo.store.value).toByteArray()) } }.isSuccess
            }
            if (ok) repo.update { it.copy(settings = it.settings.copy(lastBackup = System.currentTimeMillis())) }
            message = if (ok) "Backup saved." else "The backup couldn't be saved."
        }
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val st = withContext(Dispatchers.IO) { runCatching { repo.decode(context.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }) }.getOrNull() }
            if (st == null) message = "That file isn't a Purrse backup." else pendingRestore = st
        }
    }
    val csv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = repo.ledger.csv(repo.store.value, if (csvMonth) repo.ledger.period(YearMonth.now()) else null)
            val ok = withContext(Dispatchers.IO) { runCatching { context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(text.toByteArray()) } }.isSuccess }
            message = if (ok) "CSV saved." else "The CSV couldn't be saved."
        }
    }

    InnerScreen("Backup, restore and export", nav) {
        SectionCard(title = "Backup") {
            Muted("Saves everything in one file. Pick Google Drive on the Save screen to keep it in your Drive, or any folder on the phone.")
            Gap(8.dp)
            Button(onClick = { backup.launch("purrse-backup-${LocalDate.now()}.json") }, shapes = ButtonDefaults.shapes()) { Text("Back up now") }
        }
        SectionCard(title = "Restore") {
            Muted("Replaces everything in Purrse with a backup file. Purrse keeps a copy of what's here first, so you can go back.")
            Gap(8.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { restore.launch(arrayOf("application/json", "application/octet-stream", "*/*")) }, shapes = ButtonDefaults.shapes()) { Text("Restore from a file") }
                if (repo.goBackCopies().isNotEmpty()) TextButton(onClick = { goBack = true }) { Text("Go back") }
            }
        }
        SectionCard(title = "Export") {
            Segmented(listOf(true to "This month", false to "Everything"), csvMonth, { csvMonth = it })
            Gap(8.dp)
            FilledTonalButton(onClick = { csv.launch(if (csvMonth) "purrse-${YearMonth.now()}.csv" else "purrse-all.csv") }, shapes = ButtonDefaults.shapes()) { Text("Export as CSV") }
        }
        message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
    }

    pendingRestore?.let { st ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text("Replace everything with this backup?") },
            text = { Text("The backup has ${st.accounts.size} accounts and ${st.txs.size} transactions, the newest from ${st.txs.maxOfOrNull { it.time }?.let { DateFormat.getDateInstance().format(Date(it)) } ?: "no date"}. Now Purrse has ${s.accounts.size} accounts and ${s.txs.size} transactions.") },
            confirmButton = { TextButton(onClick = { scope.launch { repo.restore(st.copy(settings = st.settings.copy(setupDone = true))); message = "Restored." }; pendingRestore = null }) { Text("Replace") } },
            dismissButton = { TextButton(onClick = { pendingRestore = null }) { Text("Cancel") } },
        )
    }
    if (goBack) {
        val copies = remember { repo.goBackCopies() }
        AlertDialog(
            onDismissRequest = { goBack = false },
            title = { Text("Go back to before a restore") },
            text = {
                Column {
                    copies.forEach { f ->
                        val time = f.name.removePrefix("before-restore-").removeSuffix(".json").toLongOrNull()
                        TextButton(onClick = {
                            scope.launch {
                                val old = withContext(Dispatchers.IO) { runCatching { repo.decode(f.readText()) }.getOrNull() }
                                if (old != null) { repo.restore(old); message = "Back to how it was." } else message = "That copy couldn't be read."
                            }
                            goBack = false
                        }) { Text(time?.let { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it)) } ?: f.name) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { goBack = false }) { Text("Cancel") } },
        )
    }
}
