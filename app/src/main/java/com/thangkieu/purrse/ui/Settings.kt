@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.thangkieu.purrse.ui

import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.lazy.itemsIndexed
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.thangkieu.purrse.core.Pattern
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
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
import com.thangkieu.purrse.core.format
import com.thangkieu.purrse.core.short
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
private fun NavRow(title: String, sub: String? = null, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, line: Boolean = true, external: Boolean = false, onClick: () -> Unit) {
    // A thin line above every option but the first in its box, starting under the text like the design's lists.
    if (line) androidx.compose.material3.HorizontalDivider(Modifier.padding(start = if (icon != null) 40.dp else 0.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        // A line icon in the accent colour, like the design.
        if (icon != null) { Icon(icon, null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary); HGap(16.dp) }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (sub != null) Muted(sub)
        }
        // Opens outside Purrse (a web page): the external mark, not the arrow for a page inside the app.
        if (external) Icon(LineIcons.External, "Opens in your browser", Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        else Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun InnerScreen(title: String, nav: Nav, fab: (@Composable () -> Unit)? = null, actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {}, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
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
    Scaffold(topBar = { BackBar("Settings", nav) }) { pad -> SettingsList(repo, s, nav, Modifier.padding(pad).fillMaxSize()) }
}

/** The Settings tab, also used by the Settings screen. */
@Composable
fun SettingsList(repo: Repo, s: Store, nav: Nav, modifier: Modifier) {
    val context = LocalContext.current
    var access by remember { mutableStateOf(AlertListener.hasAccess(context)) }
    LifecycleResumeEffect(Unit) { access = AlertListener.hasAccess(context); onPauseOrDispose {} }
    Column(modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 12.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard(title = "Set up once") {
            NavRow("Accounts and cards", "${s.accounts.size} · icon, job, limit, card digits", LineIcons.Wallet, line = false) { nav.push(Screen.Accounts) }
            NavRow("Categories", "${s.categories.size} · with icons", LineIcons.Tag) { nav.push(Screen.Categories) }
            NavRow("Recurring", "${s.repeats.size} · monthly or yearly", LineIcons.Repeat) { nav.push(Screen.Repeats) }
            NavRow("Monthly plan", "${s.plan.size} · salary and usual moves", LineIcons.Calendar) { nav.push(Screen.Plan) }
            NavRow("Goals and caps", "${s.goals.size}", LineIcons.Flag) { nav.push(Screen.Goals) }
            NavRow("Exchange rates", s.settings.ratesAt?.let { "From MAS · updated ${whenText(it).replaceFirstChar { c -> c.lowercase() }}" } ?: "From MAS · not fetched yet", LineIcons.Swap) { nav.push(Screen.Rates) }
        }
        SectionCard(title = "Reading alerts") {
            NavRow("Notification access", if (access) "On" else "Off · Purrse can't read alerts", LineIcons.Bell, line = false) { nav.push(Screen.Alerts) }
            NavRow("Bank apps", "${s.settings.alertApps.size} picked · only these are read", LineIcons.Phone) { nav.push(Screen.BankApps) }
            NavRow("Notification parsers", "${s.patterns.size} · edit, import or export", LineIcons.TextT) { nav.push(Screen.Patterns) }
        }
        SectionCard(title = "Look") {
            Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(LineIcons.Sun, null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary); HGap(16.dp)
                Text("Theme", style = MaterialTheme.typography.bodyLarge)
            }
            Segmented(listOf("system" to "System", "light" to "Light", "dark" to "Dark"), s.settings.theme, { v -> repo.launchUpdate { st -> st.copy(settings = st.settings.copy(theme = v)) } })
            Gap(8.dp)
            Label("Accent colour")
            AccentPicker(s.settings.accent) { v -> repo.launchUpdate { st -> st.copy(settings = st.settings.copy(accent = v)) } }
            Gap(4.dp)
            NavRow("Cover photos", "Photos or videos at the top. Tap for the next one.", LineIcons.Image) { nav.push(Screen.Covers) }
        }
        SectionCard(title = "Your data") {
            val driveState by remember { com.thangkieu.purrse.data.DriveBackup.get(context).store.state }.collectAsState()
            val fileBackup = s.settings.lastBackup?.let { "last file backup " + whenText(it).replaceFirstChar { c -> c.lowercase() } }
            NavRow(
                "Backup, restore and export",
                if (driveState.connected) "Google Drive · " + (if (driveState.savedAt > 0) "last " + whenText(driveState.savedAt).replaceFirstChar { c -> c.lowercase() } else "no backup yet")
                else fileBackup?.replaceFirstChar { it.uppercase() } ?: "Google Drive, a file, or CSV",
                LineIcons.Cloud, line = false,
            ) { nav.push(Screen.Data) }
            Gap(6.dp)
            // One short note in place of three rows: where the data lives and the only times Purrse goes online.
            Muted("Everything stays on this phone. Purrse only goes online for MAS's daily exchange rates and your own Google Drive backups. No bank logins.")
        }
        SectionCard(title = "About") {
            val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "" }
            Text("Purrse ${version}", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Gap(4.dp)
            Muted("A spending and cash-flow tracker for your accounts in Singapore. It reads the notifications of the bank apps you pick, with no subscriptions and no ads.")
            Gap(8.dp)
            NavRow("Privacy policy", "What Purrse reads and keeps", LineIcons.Shield, external = true) {
                context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(PRIVACY_URL)))
            }
        }
        Credit()
    }
}

/** Accent colours, each dark enough for white text. */
@Composable
private fun AccentPicker(selected: String, onPick: (String) -> Unit) {
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AccentChoices.forEach { (hex, name) ->
            val on = hex.equals(selected, true)
            Box(
                Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).background(parseColor(hex))
                    .clickable(onClickLabel = name) { onPick(hex) },
                contentAlignment = Alignment.Center,
            ) { if (on) Icon(Icons.Filled.Check, "$name, picked", tint = Color.White) }
        }
    }
}

/** Purrse's privacy policy, the same page the Google Play listing links to. */
const val PRIVACY_URL = "https://purrse.purrspective.uk/privacy"

@Composable
fun Credit(onDark: Boolean = false) {
    val text = buildAnnotatedString {
        append("Made with ❤️ by ")
        withLink(LinkAnnotation.Url("https://me.purrspective.uk", TextLinkStyles(SpanStyle(color = if (onDark) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)))) {
            append("thangkieu")
        }
        append(" in Singapore")
    }
    Text(text, Modifier.fillMaxWidth().padding(vertical = 16.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium, color = if (onDark) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant)
}

// ---------------- Accounts ----------------

@Composable
fun AccountsSettings(repo: Repo, s: Store, nav: Nav) {
    var deletingAcc by remember { mutableStateOf<com.thangkieu.purrse.core.Account?>(null) }
    InnerScreen("Accounts and cards", nav, fab = { AddFab("Add account") { nav.push(Screen.AccountEdit(null)) } }) {
        if (s.accounts.isEmpty()) Muted("No accounts yet. Add each bank account, credit card, cash and investment account you want to follow.")
        else Muted("To change the order, tap Arrange on the Accounts tab.")
        s.accounts.sortedBy { it.order }.forEach { a -> key(a.id) { SwipeToDelete({ deletingAcc = a }, RoundedCornerShape(24.dp)) {
            SectionCard {
                Row(Modifier.fillMaxWidth().clickable { nav.push(Screen.AccountEdit(a.id)) }, verticalAlignment = Alignment.CenterVertically) {
                    ItemIcon(a.icon, a.name, parseColor(a.color))
                    HGap()
                    Column(Modifier.weight(1f)) {
                        Text(a.name, style = MaterialTheme.typography.bodyLarge)
                        Muted(listOfNotNull(typeLabel(a.type), a.job.ifEmpty { null }, a.last4.takeIf { it.isNotEmpty() }?.joinToString { "··$it" },
                            if (!a.sendsAlerts) "no alerts" else null).joinToString(" · "))
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
                }
            }
        } } }
    }
    deletingAcc?.let { a ->
        ConfirmDelete("Delete ${a.name}?", "Its transactions are deleted too, and moves to or from it lose that side.", onYes = {
            repo.launchUpdate { repo.ledger.deleteAccount(it, a.id) }; deletingAcc = null
        }, onNo = { deletingAcc = null })
    }
}

@Composable
fun AccountEditScreen(repo: Repo, s: Store, nav: Nav, id: String?, onSaved: (() -> Unit)? = null) {
    val old = s.accounts.firstOrNull { it.id == id }
    var name by remember { mutableStateOf(old?.name ?: "") }
    var type by remember { mutableStateOf(old?.type ?: AccountType.BANK) }
    var job by remember { mutableStateOf(old?.job ?: "") }
    var color by remember { mutableStateOf(old?.color ?: Defaults.colors[s.accounts.size % Defaults.colors.size]) }
    var icon by remember { mutableStateOf(old?.icon) }
    var last4 by remember { mutableStateOf(old?.last4?.joinToString(", ") ?: "") }
    var billFrom by remember { mutableStateOf(old?.billFromId) }
    var limit by remember { mutableStateOf(old?.monthlyLimit?.let { Money.editText(it) } ?: "") }
    var meant by remember { mutableStateOf(old?.meantFor?.toSet() ?: emptySet()) }
    var alerts by remember { mutableStateOf(old?.sendsAlerts ?: true) }
    var opening by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf(old?.currency ?: com.thangkieu.purrse.core.Currencies.SGD) }
    var fee by remember { mutableStateOf(old?.foreignFeeBps?.let { "%.2f".format(it / 100.0).trimEnd('0').trimEnd('.') } ?: "") }
    val sym = com.thangkieu.purrse.core.Currencies.of(currency).symbol
    var confirmDelete by remember { mutableStateOf(false) }
    val digits = last4.split(',', ' ').map { it.trim() }.filter { it.length == 4 && it.all(Char::isDigit) }

    // Save sits in the top bar, beside the ⋮ menu, so it is always in view however long the form is.
    val save: () -> Unit = {
                val acc = Account(
                    id = old?.id ?: Repo.newId(), name = name.trim(), type = type, job = job.trim(), color = color, icon = icon, last4 = digits,
                    billFromId = if (type == AccountType.CARD) billFrom else null, monthlyLimit = Money.parse(limit)?.takeIf { it > 0 },
                    foreignFeeBps = fee.toDoubleOrNull()?.takeIf { it > 0 && it < 100 }?.let { kotlin.math.round(it * 100).toInt() },
                    meantFor = meant.toList(), sendsAlerts = alerts, order = old?.order ?: (s.accounts.maxOfOrNull { it.order } ?: -1) + 1,
                    currency = currency,
                )
                val open = Money.parse(opening)?.takeIf { it > 0 }
                repo.launchUpdate { st ->
                    val accounts = if (old == null) st.accounts + acc else st.accounts.map { if (it.id == acc.id) acc else it }
                    val txs = if (open != null) st.txs + Tx(Repo.newId(), TxKind.OPENING, if (type == AccountType.CARD) -open else open, System.currentTimeMillis(), acc.id, merchant = "Starting balance", source = "Set when you added the account") else st.txs
                    st.copy(accounts = accounts, txs = txs)
                }
                if (onSaved != null) onSaved() else nav.back()
    }

    InnerScreen(if (old == null) "Add account" else "Edit account", nav, actions = {
        Button(onClick = save, enabled = name.isNotBlank(), shapes = ButtonDefaults.shapes(), contentPadding = PaddingValues(horizontal = 16.dp)) {
            Icon(Icons.Filled.Check, null, Modifier.size(18.dp)); HGap(6.dp); Text("Save")
        }
        if (old != null) MoreMenu(listOf(MenuItem("Delete account", LineIcons.Trash) { confirmDelete = true })) else HGap(12.dp)
    }) {
        IconPickField(icon, name.ifBlank { "?" }, color) { icon = it }
        Field(name, { name = it }, "Name", placeholder = "UOB One")
        PickField("Kind", AccountType.entries.map { Pick(it, typeLabel(it)) }, type, { type = it; if (it == AccountType.INVEST) alerts = false })
        var customJob by remember { mutableStateOf(job.isNotEmpty() && job !in Defaults.jobs) }
        PickField(
            "Its job", Defaults.jobs.map { Pick(it, it) } + Pick(CUSTOM, "In my own words"), if (customJob) CUSTOM else job.ifEmpty { null },
            { v -> if (v == CUSTOM) { customJob = true } else { customJob = false; job = v } },
            menu = true,
        )
        AnimatedVisibility(customJob) { Field(job, { job = it }, "Its job, in your words") }
        PickField("Currency", com.thangkieu.purrse.core.Currencies.all.map { Pick(it.code, "${it.code} · ${it.name}", sub = it.symbol) }, currency, { currency = it })
        if (currency != com.thangkieu.purrse.core.Currencies.SGD) Muted("Amounts in this account are entered and shown in ${com.thangkieu.purrse.core.Currencies.of(currency).name}s. Totals convert them to SGD at MAS's rate.")
        if (old != null && currency != old.currency) Muted("Changing the currency doesn't convert amounts already here. It only says what they were in.")
        Label("Colour")
        ColorPicker(color) { color = it }
        Field(last4, { last4 = it }, "Last four digits of its cards or account", placeholder = "4821, 0917")
        Muted("Alerts with these digits are counted here. Separate several with commas.")
        if (type == AccountType.CARD) {
            PickField("Bill paid from", s.accounts.filter { it.id != id && it.type != AccountType.CARD }.map { Pick(it.id, it.name, it.icon, it.color) }, billFrom, { billFrom = it })
            Muted("Paying the card bill counts as a move between your accounts, not as spending.")
        }
        AmountField(limit, { limit = it }, label = "Monthly spending limit (optional, $sym)")
        Field(fee, { v -> fee = v.filter { it.isDigit() || it == '.' } }, "Fee on charges in other currencies (%, optional)", keyboard = androidx.compose.ui.text.input.KeyboardType.Decimal)
        Muted("Added when Purrse works out a foreign charge from the exchange rate. Your bank's card terms list this fee. Leave it empty if you don't know it.")
        MultiPickField("Meant for (optional)", categoryPicks(s), meant, { meant = it })
        Muted("A payment in another category from this account shows under Needs you.")
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Sends alerts")
                Muted("Off for accounts like IBKR or SRS. You tick their planned moves by hand on Flows.")
            }
            Switch(alerts, { alerts = it })
        }
        if (old == null) AmountField(opening, { opening = it }, label = if (type == AccountType.CARD) "What you owe now (optional, $sym)" else "Balance now (optional, $sym)")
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
        Muted("Tap to change. Swipe left to delete.")
        s.categories.sortedBy { it.order }.forEach { c ->
            key(c.id) { CategoryRow(s, c, onEdit = { editing = c }, onDelete = { deleting = c }) }
        }
    }
    editing?.let { c ->
        var name by remember(c) { mutableStateOf(c.name) }
        var color by remember(c) { mutableStateOf(c.color) }
        var icon by remember(c) { mutableStateOf(c.icon) }
        FullScreen(if (c.id.isEmpty()) "New category" else "Edit category", { editing = null }, actions = {
            TextButton(enabled = name.isNotBlank(), onClick = {
                repo.launchUpdate { st ->
                    if (c.id.isEmpty()) st.copy(categories = st.categories + c.copy(id = Repo.newId(), name = name.trim(), color = color, icon = icon))
                    else st.copy(categories = st.categories.map { if (it.id == c.id) it.copy(name = name.trim(), color = color, icon = icon) else it })
                }
                editing = null
            }) { Text("Save") }
        }) { pad ->
            Column(Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                IconPickField(icon, name.ifBlank { "?" }, color) { icon = it }
                Field(name, { name = it }, "Name")
                Label("Colour")
                ColorPicker(color) { color = it }
            }
        }
    }
    deleting?.let { c ->
        var into by remember(c) { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete ${c.name}?") },
            text = {
                Column {
                    Text("Move its spending, recurring payments, parsers and account links into:")
                    Gap(8.dp)
                    PickField("Move into", listOf(Pick<String?>(null, "No category")) + categoryPicks(s).filter { it.value != c.id }.map { Pick<String?>(it.value, it.label, it.icon, it.color) }, into, { into = it })
                }
            },
            confirmButton = { TextButton(onClick = { repo.launchUpdate { repo.ledger.deleteCategory(it, c.id, into) }; deleting = null }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
}

/** A category row. Sliding it left shows Delete, the same as every other list; Delete then asks where its spending goes. */
@Composable
private fun CategoryRow(s: Store, c: Category, onEdit: () -> Unit, onDelete: () -> Unit) {
    val count = s.txs.count { it.categoryId == c.id }
    SwipeToDelete(onDelete) {
        Surface(onClick = onEdit, shape = RoundedCornerShape(20.dp), color = cardColor(), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                ItemIcon(c.icon, c.name, parseColor(c.color))
                HGap()
                Column(Modifier.weight(1f)) {
                    Text(c.name)
                    Muted("$count transaction${if (count == 1) "" else "s"}")
                }
                Dot(parseColor(c.color), 12.dp)
            }
        }
    }
}

// ---------------- Repeats ----------------

private const val CUSTOM = "\u0000custom"

private val monthNames = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

@Composable
fun RepeatsScreen(repo: Repo, s: Store, nav: Nav) {
    val now = System.currentTimeMillis()
    val monthly = s.repeats.filter { it.frequency == Frequency.MONTHLY }.sumOf { it.amount }
    val yearly = s.repeats.filter { it.frequency == Frequency.YEARLY }.sumOf { it.amount }
    var deletingR by remember { mutableStateOf<Repeat?>(null) }
    deletingR?.let { r ->
        ConfirmDelete("Delete ${r.name}?", "It stops being added. Payments already added stay.", onYes = {
            repo.launchUpdate { st -> st.copy(repeats = st.repeats.filter { it.id != r.id }) }; deletingR = null
        }, onNo = { deletingR = null })
    }
    InnerScreen("Recurring", nav, fab = { AddFab("Add recurring") { nav.push(Screen.RepeatEdit(null)) } }) {
        Muted("Monthly or yearly. Set up once. On the day, Purrse adds it and lets you know. A bank alert for the same payment is merged into it.")
        if (s.repeats.isNotEmpty()) SectionCard(title = "${Money.short(monthly)}/mo · ${Money.short(yearly)}/yr") {
            s.repeats.sortedBy { repo.ledger.nextDue(it, now) }.forEachIndexed { i, r ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                val rc = s.categories.firstOrNull { it.id == r.categoryId }
                key(r.id) { SwipeToDelete({ deletingR = r }, RoundedCornerShape(12.dp)) {
                Row(Modifier.fillMaxWidth().background(cardColor()).clickable { nav.push(Screen.RepeatEdit(r.id)) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    ItemIcon(rc?.icon, r.name, parseColor(rc?.color ?: "#7A7468"), 32.dp)
                    HGap()
                    Column(Modifier.weight(1f)) {
                        Text(r.name)
                        val d = repo.ledger.nextDue(r, now)
                        Muted("${if (r.frequency == Frequency.MONTHLY) "Monthly" else "Yearly"} · next ${d.dayOfMonth} ${monthNames[d.monthValue - 1]}" + if (r.amountCanChange) " · amount can change" else "")
                    }
                    Text(Money.format(r.amount), fontWeight = FontWeight.Medium)
                }
                } }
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
    InnerScreen(if (old == null) "Add recurring" else "Edit recurring", nav, actions = {
        if (old != null) MoreMenu(listOf(MenuItem("Delete recurring", LineIcons.Trash) { repo.launchUpdate { st -> st.copy(repeats = st.repeats.filter { it.id != old.id }) }; nav.back() }))
    }) {
        Field(name, { name = it }, "Name", placeholder = "Singtel")
        AmountField(amount, { amount = it })
        Label("How often")
        Segmented(listOf(Frequency.MONTHLY to "Monthly", Frequency.YEARLY to "Yearly"), freq, { freq = it })
        AnimatedVisibility(freq == Frequency.YEARLY) { PickField("Month", (1..12).map { Pick(it, monthNames[it - 1]) }, month, { month = it }) }
        PickField("Day of the month", (1..31).map { Pick(it.toString(), ordinal(it)) }, day, { day = it })
        Muted("In shorter months, 29 to 31 fall on the last day.")
        PickField("Paid with", accountPicks(s), acc, { acc = it })
        PickField("Category", categoryPicks(s), cat, { cat = it })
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
                key(m.id) { SwipeToDelete({ repo.launchUpdate { st -> st.copy(plan = st.plan.filter { it.id != m.id }) } }, RoundedCornerShape(12.dp)) {
                Row(Modifier.fillMaxWidth().background(cardColor()).clickable { editing = m }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${m.fromId?.let { accountName(s, it) } ?: m.label.ifEmpty { "Salary" }} → ${accountName(s, m.toId)}")
                        Muted("Around the ${ordinal(m.day)}")
                    }
                    Text(Money.short(m.amount), fontWeight = FontWeight.Medium)
                }
                } }
            }
        }
    }
    editing?.let { m ->
        var from by remember(m) { mutableStateOf(m.fromId) }
        var to by remember(m) { mutableStateOf(m.toId) }
        var amount by remember(m) { mutableStateOf(if (m.amount > 0) Money.editText(m.amount) else "") }
        var day by remember(m) { mutableStateOf(m.day.toString()) }
        var label by remember(m) { mutableStateOf(m.label) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (m.id.isEmpty()) "Add a move" else "Edit move") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    PickField("From", listOf(Pick<String?>(null, "Salary or outside")) + accountPicks(s).map { Pick<String?>(it.value, it.label, it.icon, it.color) }, from, { from = it })
                    Gap(8.dp)
                    PickField("To", accountPicks(s).filter { it.value != from }, to.ifEmpty { null }, { to = it })
                    Gap(8.dp)
                    AmountField(amount, { amount = it })
                    Gap(8.dp)
                    PickField("Around which day", (1..31).map { Pick(it.toString(), ordinal(it)) }, day, { day = it })
                    Gap(8.dp)
                    Field(label, { label = it }, "Name (optional)")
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
                key(g.id) { SwipeToDelete({ repo.launchUpdate { st -> st.copy(goals = st.goals.filter { it.id != g.id }) } }, RoundedCornerShape(12.dp)) {
                Row(Modifier.fillMaxWidth().background(cardColor()).clickable { editing = g }.padding(vertical = 10.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(g.name)
                        Muted("${accountName(s, g.accountId)} · ${if (g.kind == GoalKind.YEARLY_CAP) "each year" else "each month"}")
                    }
                    Text(Money.short(g.amount), fontWeight = FontWeight.Medium)
                }
                } }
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
                    Field(name, { name = it }, "Name", placeholder = "SRS yearly cap")
                    Gap(8.dp)
                    PickField("Money going into", accountPicks(s), acc.ifEmpty { null }, { acc = it })
                    Gap(8.dp)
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
    InnerScreen("Reading notifications", nav) {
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
            Muted("${s.settings.alertApps.size} picked. Purrse reads notifications from these apps only.")
            Gap(8.dp)
            FilledTonalButton(onClick = { nav.push(Screen.BankApps) }, shapes = ButtonDefaults.shapes()) { Text("Pick bank apps") }
        }
        SectionCard(title = "Purrse's own notifications") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text("Alerts to check"); Muted("When an alert from a picked bank app arrives that Purrse can't read yet") }
                Switch(s.settings.notifyAlerts, { v -> repo.launchUpdate { st -> st.copy(settings = st.settings.copy(notifyAlerts = v)) } })
            }
            Gap(8.dp)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text("New transactions"); Muted("When Purrse writes a transaction from a bank alert") }
                Switch(s.settings.notifyTxs, { v -> repo.launchUpdate { st -> st.copy(settings = st.settings.copy(notifyTxs = v)) } })
            }
            Gap(4.dp)
            Muted("On the lock screen these show only \"New transaction\" or \"An alert to check\", without the amount.")
        }
        SectionCard(title = "Merge duplicates") {
            Muted("The same amount from the same account within this time counts once, for banks that send both an app alert and an email.")
            Gap(8.dp)
            Segmented(listOf(2 to "2 min", 5 to "5 min", 10 to "10 min", 30 to "30 min"), s.settings.mergeMinutes, { m ->
                repo.launchUpdate { st -> st.copy(settings = st.settings.copy(mergeMinutes = m)) }
            })
        }
        SectionCard(title = "Try it") {
            Muted("Paste a bank alert from an SMS or email to test a parser or teach a new one.")
            Gap(8.dp)
            FilledTonalButton(onClick = { pasting = true }, shapes = ButtonDefaults.shapes()) { Text("Paste an alert") }
        }
    }
    if (pasting) PasteDialog { pasting = false }
}

/** Pick the bank apps from the apps on this phone. Listing launcher apps needs no extra permission. */
@Composable
fun BankAppsScreen(repo: Repo, s: Store, nav: Nav) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val installed by produceState<List<Pair<String, String>>?>(null) {
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(intent, 0).map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
                .filter { it.first != context.packageName }.distinctBy { it.first }.sortedBy { it.second.lowercase() }
        }
    }
    val all = (installed ?: emptyList()).toMutableList().apply {
        (s.settings.alertApps + s.settings.seenApps.keys).distinct().forEach { pkg -> if (none { it.first == pkg }) add(pkg to (s.settings.seenApps[pkg] ?: pkg)) }
    }
    // Picked apps come first, in the order they had when the screen opened, so rows don't jump while you tick.
    val pickedAtOpen = remember { s.settings.alertApps.toSet() }
    val shown = all.filter { query.isBlank() || it.second.contains(query, true) || it.first.contains(query, true) }
        .sortedWith(compareByDescending<Pair<String, String>> { it.first in pickedAtOpen }.thenBy { it.second.lowercase() })
    Scaffold(topBar = { BackBar("Bank apps", nav) }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp)) {
            item {
                Muted("Tick the apps that send your bank and card alerts. Purrse reads notifications from ticked apps only, and never from the others.")
                Gap(8.dp)
                Field(query, { query = it }, "Search apps")
                Gap(8.dp)
                if (installed == null) Muted("Loading your apps…")
            }
            itemsIndexed(shown, key = { _, app -> app.first }) { i, (pkg, label) ->
                val on = pkg in s.settings.alertApps
                Row(
                    Modifier.listCard(i, shown.lastIndex).clip(RoundedCornerShape(16.dp)).clickable { setApp(repo, pkg, label, !on) }.padding(vertical = 6.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(pkg, label, 40.dp)
                    HGap()
                    Column(Modifier.weight(1f)) {
                        Text(label, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Muted(pkg, maxLines = 1)
                    }
                    RoundCheck(on, null)
                }
            }
        }
    }
}

private fun setApp(repo: Repo, pkg: String, label: String, on: Boolean) = repo.launchUpdate { st ->
    val set = st.settings
    st.copy(settings = set.copy(
        alertApps = if (on) (set.alertApps + pkg).distinct() else set.alertApps - pkg,
        seenApps = if (on && pkg !in set.seenApps) set.seenApps + (pkg to label) else set.seenApps,
    ))
}

private val wordingJson = Json { ignoreUnknownKeys = true; encodeDefaults = true; explicitNulls = false; prettyPrint = true }

@Composable
fun PatternsScreen(repo: Repo, s: Store, nav: Nav) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<Pattern?>(null) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            // Wordings only point at an account or category by id, so those ids are left out of the file.
            val list = repo.store.value.patterns.map { it.copy(accountId = null, categoryId = null) }
            val ok = withContext(Dispatchers.IO) { runCatching { context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(wordingJson.encodeToString(ListSerializer(Pattern.serializer()), list).toByteArray()) } }.isSuccess }
            message = if (ok) "Saved ${list.size} parsers." else "The file couldn't be saved."
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val list = withContext(Dispatchers.IO) {
                runCatching { wordingJson.decodeFromString(ListSerializer(Pattern.serializer()), context.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }) }.getOrNull()
            }
            // Only wordings whose rule compiles are kept, and ones already here are skipped.
            val good = list?.filter { runCatching { Regex(it.regex) }.isSuccess }
            if (good == null) { message = "That file isn't a list of parsers."; return@launch }
            var added = 0
            repo.update { st ->
                val fresh = good.filter { g -> st.patterns.none { it.regex == g.regex && it.app == g.app } }.map { it.copy(id = Repo.newId(), created = System.currentTimeMillis()) }
                added = fresh.size
                st.copy(patterns = st.patterns + fresh)
            }
            message = "Added $added parser${if (added == 1) "" else "s"}. Check the account and category on each."
        }
    }
    InnerScreen("Notification parsers", nav, actions = {
        MoreMenu(listOfNotNull(
            MenuItem("Import from a file", LineIcons.Download) { import.launch(arrayOf("application/json", "*/*")) },
            if (s.patterns.isNotEmpty()) MenuItem("Export to a file", LineIcons.Upload) { export.launch("purrse-parsers.json") } else null,
        ))
    }) {
        Muted("A parser tells Purrse how to read one bank's notification. Tap one to change what it picks up, its account or its category. Swipe left to delete.")
        message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        if (s.patterns.isEmpty()) Muted("None yet. Teach one from Alerts to check, or import a file of parsers.")
        s.patterns.forEach { p ->
            key(p.id) { SwipeToDelete({ deleting = p }) { ParserCard(s, p) { nav.push(Screen.Teach(null, p.id)) } } }
        }
    }
    deleting?.let { p ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete this parser?") },
            text = { Text("New alerts like it go to Alerts to check again. Transactions already read stay.") },
            confirmButton = { TextButton(onClick = { repo.launchUpdate { st -> st.copy(patterns = st.patterns.filter { it.id != p.id }) }; deleting = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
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
        DriveSection(s)
        SectionCard(title = "Backup file") {
            Muted("Saves your data in one file, in any folder you pick. Cover photos and pictures aren't in the file; Google Drive backup includes them.")
            Gap(8.dp)
            Button(onClick = { backup.launch("purrse-backup-${LocalDate.now()}.json") }, shapes = ButtonDefaults.shapes()) { Text("Save a backup file") }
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

// ---------------- Google Drive backup ----------------

/**
 * Google Drive backup, with the shared Purr Drive library: connect, back up now, weekly backup, restore from any phone's
 * backup, and disconnect. Purrse only backs up; there is no sync between phones.
 */
@Composable
fun DriveSection(s: Store, forRestore: Boolean = false) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { com.thangkieu.purrse.data.DriveBackup.get(context) }
    val state by db.store.state.collectAsState()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var after by remember { mutableStateOf<(suspend (String) -> Unit)?>(null) }
    var backups by remember { mutableStateOf<List<uk.purrspective.drive.DriveFile>?>(null) }
    var picked by remember { mutableStateOf<com.thangkieu.purrse.data.DriveBackup.Unpacked?>(null) }
    var disconnecting by remember { mutableStateOf(false) }

    // Runs [then] with a Drive token, showing Google's permission screen first if it asks for it.
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        val next = after ?: return@rememberLauncherForActivityResult
        after = null
        when (val a = db.access.afterConsent(r.data)) {
            is uk.purrspective.drive.DriveAuth.Token -> scope.launch { next(a.token) }
            is uk.purrspective.drive.DriveAuth.Failed -> { busy = false; message = a.message }
            else -> busy = false
        }
    }
    fun withToken(pick: Boolean = false, then: suspend (String) -> Unit) {
        busy = true; message = null
        scope.launch {
            when (val a = db.drive.authorize(pick)) {
                is uk.purrspective.drive.DriveAuth.Token -> then(a.token)
                is uk.purrspective.drive.DriveAuth.NeedsYou -> {
                    after = then
                    consent.launch(androidx.activity.result.IntentSenderRequest.Builder(a.ask.intentSender).build())
                }
                is uk.purrspective.drive.DriveAuth.Failed -> { busy = false; message = a.message }
            }
        }
    }

    SectionCard(title = "Google Drive") {
        if (!state.connected) {
            Muted(if (forRestore) "Connect the Google account that has your Purrse backups, then pick the one to restore. Purrse can only see its own backups folder."
                else "Backs up Purrse to a Purrse backups folder in your own Google Drive. Purrse can only see that folder. It keeps five backups for this phone, and you can restore one on a new phone.")
            Gap(8.dp)
            Button(enabled = !busy, onClick = {
                withToken(pick = true) { t ->
                    val problem = db.drive.connect(t)
                    if (problem != null) message = problem
                    else if (forRestore) db.drive.list(t).onSuccess { backups = it }.onFailure { message = it.message }
                    else message = "Connected. Your first backup is in Drive."
                    busy = false
                }
            }, shapes = ButtonDefaults.shapes()) { Text(if (busy) "Connecting…" else "Connect Google Drive") }
        } else {
            InfoRow("Account", state.email ?: "Connected")
            InfoRow("Last backup", if (state.savedAt > 0) DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(state.savedAt)) else "None yet")
            if (state.copies > 0) InfoRow("Kept in Drive", "${state.copies} for this phone")
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Back up every week", style = MaterialTheme.typography.bodyLarge)
                    Muted(if (state.misses > 0) "The last weekly backup didn't go through. Tap Back up now." else "Even when Purrse is closed")
                }
                Switch(state.weekly, { on -> scope.launch { db.drive.setWeekly(on) } })
            }
            Gap(4.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = !busy, onClick = {
                    withToken { t -> message = db.backUp(t, automatic = false) ?: "Backed up to Drive."; busy = false }
                }, shapes = ButtonDefaults.shapes()) { Text("Back up now") }
                FilledTonalButton(enabled = !busy, onClick = {
                    withToken { t ->
                        db.drive.list(t).onSuccess { backups = it }.onFailure { message = it.message }
                        busy = false
                    }
                }, shapes = ButtonDefaults.shapes()) { Text("Restore") }
            }
            TextButton(onClick = { disconnecting = true }) { Text("Disconnect") }
        }
        if (busy) LinearWavyProgressIndicator(Modifier.fillMaxWidth())
        message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
    }

    backups?.let { list ->
        AlertDialog(
            onDismissRequest = { backups = null },
            title = { Text("Restore from Drive") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (list.isEmpty()) Muted("There are no Purrse backups in your Drive yet.")
                    list.forEach { f ->
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                            backups = null
                            withToken { t ->
                                val zip = java.io.File(context.cacheDir, "drive-fetched.zip")
                                when (val r = db.drive.fetch(t, f.id, zip)) {
                                    uk.purrspective.drive.Fetched.Ready -> {
                                        val u = withContext(Dispatchers.IO) { db.unpack(zip) }
                                        zip.delete()
                                        if (u == null) message = "That backup couldn't be read." else picked = u
                                    }
                                    uk.purrspective.drive.Fetched.Locked -> message = "That backup is locked, and Purrse doesn't lock its backups."
                                    is uk.purrspective.drive.Fetched.Problem -> message = r.message
                                }
                                busy = false
                            }
                        }.padding(vertical = 8.dp)) {
                            Text(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(f.createdAt)), style = MaterialTheme.typography.bodyLarge)
                            Muted(listOfNotNull(
                                if (f.here) "This phone" else f.device,
                                f.labels["transactions"]?.let { "$it transactions" },
                            ).joinToString(" · "))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { backups = null }) { Text("Close") } },
        )
    }
    picked?.let { u ->
        AlertDialog(
            onDismissRequest = { picked = null },
            title = { Text("Replace everything with this backup?") },
            text = { Text("The backup has ${u.store.accounts.size} accounts and ${u.store.txs.size} transactions. Now Purrse has ${s.accounts.size} accounts and ${s.txs.size} transactions. Purrse keeps a copy of what's here first, so you can go back.") },
            confirmButton = { TextButton(onClick = { picked = null; scope.launch { db.restore(u); message = "Restored from Drive." } }) { Text("Replace") } },
            dismissButton = { TextButton(onClick = { picked = null }) { Text("Cancel") } },
        )
    }
    if (disconnecting) {
        AlertDialog(
            onDismissRequest = { disconnecting = false },
            title = { Text("Disconnect Google Drive?") },
            text = { Text("Purrse stops backing up to Drive. The backups already in your Drive stay there.") },
            confirmButton = { TextButton(onClick = { disconnecting = false; scope.launch { db.drive.disconnect(); message = null } }) { Text("Disconnect") } },
            dismissButton = { TextButton(onClick = { disconnecting = false }) { Text("Cancel") } },
        )
    }
}
