@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.thangkieu.purrse.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uk.purrspective.covers.CoverState
import uk.purrspective.covers.HomeCoverPicture
import uk.purrspective.covers.rememberLoadedCover
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.thangkieu.purrse.alerts.AlertListener
import com.thangkieu.purrse.core.Money
import com.thangkieu.purrse.core.Store
import com.thangkieu.purrse.data.Repo

/**
 * First open: the welcome page over the cover, then setup: notification access and bank apps, accounts and cards,
 * the monthly plan, and a last step with Purrse's own notifications and Drive backup. Steps 2 and 3 can be skipped,
 * and everything can be changed later in Settings.
 */
@Composable
fun SetupFlow(repo: Repo, s: Store, welcomed: Boolean, onWelcomed: () -> Unit) {
    val context = LocalContext.current
    var step by rememberSaveable { mutableIntStateOf(0) }
    var addingAccount by remember { mutableStateOf(false) }
    var pickingApps by remember { mutableStateOf(false) }
    var restoring by rememberSaveable { mutableStateOf(false) }
    var access by remember { mutableStateOf(AlertListener.hasAccess(context)) }
    LifecycleResumeEffect(Unit) { access = AlertListener.hasAccess(context); onPauseOrDispose {} }
    val notifyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val steps = 4
    val noNav = Nav(push = {}, back = { addingAccount = false; pickingApps = false; restoring = false })

    if (restoring) {
        BackHandler { restoring = false }
        // Restoring a backup marks setup as done, so Purrse goes straight to the accounts.
        InnerScreen("Restore from Google Drive", noNav) { DriveSection(s, forRestore = true) }
        return
    }
    if (!welcomed) {
        WelcomePage(onStart = onWelcomed, onRestore = { restoring = true })
        return
    }

    if (pickingApps) {
        BackHandler { pickingApps = false }
        BankAppsScreen(repo, s, noNav)
        return
    }

    if (addingAccount) {
        BackHandler { addingAccount = false }
        AccountEditScreen(repo, s, noNav, null, onSaved = { addingAccount = false })
        return
    }
    BackHandler(enabled = step > 0) { step-- }

    Scaffold(bottomBar = {
        androidx.compose.material3.Surface(color = MaterialTheme.colorScheme.background) {
            Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (step > 0) TextButton(onClick = { step-- }) { Text("Back") }
                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                if (step in 1..2) TextButton(onClick = { step++ }) { Text("Skip") }
                Button(
                    onClick = {
                        if (step < steps - 1) step++
                        else repo.launchUpdate { it.copy(settings = it.settings.copy(setupDone = true)) }
                    },
                    shapes = ButtonDefaults.shapes(),
                ) { Text(if (step < steps - 1) "Next" else "Go to my accounts") }
            }
        }
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StepBar(step, steps)
            Muted("Step ${step + 1} of $steps")
            when (step) {
                0 -> {
                    StepTitle("Let Purrse read your bank alerts")
                    Text("Android calls this notification access. Purrse uses it to turn each bank alert into a transaction, so you don't type them in.")
                    SectionCard {
                        PromiseRow(LineIcons.Check, "What Purrse reads", "Notifications from the bank apps you pick, and nothing from any other app.")
                        PromiseRow(LineIcons.Book, "What it keeps", "The amount, the shop and the card digits from each alert, on this phone only.")
                        PromiseRow(LineIcons.Lock, "What it never does", "Send your notifications anywhere, read your messages, or log in to a bank.")
                    }
                    SectionCard(title = "Notification access") {
                        if (access) Text("Notification access is on.", color = MaterialTheme.colorScheme.primary)
                        else {
                            Muted("Android opens its own setting. Turn Purrse on there, then come back.")
                            Gap(8.dp)
                            Button(onClick = { context.startActivity(Intent(AndroidSettings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }, shapes = ButtonDefaults.shapes()) { Text("Turn it on") }
                            Gap(8.dp)
                            Muted("Installed from a file? Android may say the setting is restricted. Open App info, tap ⋮ at the top right, choose Allow restricted settings, then try again.")
                            TextButton(onClick = { context.startActivity(Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))) }) { Text("Open App info") }
                        }
                    }
                    SectionCard(title = "Pick your bank apps") {
                        Muted(if (s.settings.alertApps.isEmpty()) "Purrse reads only these." else "${s.settings.alertApps.size} picked. Purrse reads only these.")
                        Gap(8.dp)
                        FilledTonalButton(onClick = { pickingApps = true }, shapes = ButtonDefaults.shapes()) { Text(if (s.settings.alertApps.isEmpty()) "Pick bank apps" else "Change") }
                    }
                }
                1 -> {
                    StepTitle("Your accounts and cards")
                    Text("Add each bank account, credit card, cash and investment account. Give each a job, its card digits and an optional monthly limit.")
                    s.accounts.sortedBy { it.order }.forEach { a ->
                        SectionCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ItemIcon(a.icon, a.name, parseColor(a.color))
                                HGap()
                                Column(Modifier.weight(1f)) {
                                    Text(a.name)
                                    Muted(listOfNotNull(typeLabel(a.type), a.job.ifEmpty { null }, a.last4.takeIf { it.isNotEmpty() }?.joinToString { "··$it" }).joinToString(" · "))
                                }
                                Text(Money.format(repo.ledger.balance(s, a.id)))
                            }
                        }
                    }
                    FilledTonalButton(onClick = { addingAccount = true }, shapes = ButtonDefaults.shapes()) { Text(if (s.accounts.isEmpty()) "Add an account" else "Add another") }
                    Muted("Don't know a card's digits? Purrse asks when an alert comes from a card it doesn't know.")
                }
                2 -> {
                    StepTitle("Salary and usual moves")
                    Text("Add your salary and the moves you make every month, like UOB to Trust. Purrse ticks them off when an alert matches, and you tick the rest on Flows.")
                    Muted("You can also do this later in Settings > Monthly plan, together with recurring payments like insurance and phone bills.")
                    SectionCard {
                        if (s.plan.isEmpty()) Muted("Nothing planned yet.")
                        s.plan.forEach { m ->
                            InfoRow("${m.fromId?.let { accountName(s, it) } ?: m.label.ifEmpty { "Salary" }} → ${accountName(s, m.toId)}", Money.short(m.amount))
                        }
                    }
                    PlanQuickAdd(repo, s)
                }
                3 -> {
                    StepTitle("You're set")
                    Text("When an alert comes in from a picked bank app, Purrse adds it. If it can't read one yet, it waits in Alerts to check, where you tap the amount and the shop once to teach it.")
                    SectionCard {
                        InfoRow("Notification access", if (access) "On" else "Off")
                        InfoRow("Bank apps", if (s.settings.alertApps.isEmpty()) "None picked" else "${s.settings.alertApps.size} picked")
                        InfoRow("Accounts", "${s.accounts.size}")
                    }
                    if (Build.VERSION.SDK_INT >= 33) SectionCard(title = "Let Purrse tell you") {
                        Muted("A notification when it reads an alert or adds a recurring payment.")
                        Gap(8.dp)
                        FilledTonalButton(onClick = { notifyPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }, shapes = ButtonDefaults.shapes()) { Text("Allow notifications") }
                    }
                    Muted("Optional: back up to your own Google Drive. You can also do it later in Settings.")
                    DriveSection(s)
                    Credit()
                }
            }
        }
    }
}

@Composable
private fun StepTitle(text: String) =
    Text(text, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)

/** Four short bars, filled up to the current step. */
@Composable
private fun StepBar(step: Int, steps: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(steps) { k ->
            androidx.compose.foundation.layout.Box(
                Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp))
                    .background(if (k <= step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer),
            )
        }
    }
}

@Composable
private fun PromiseRow(icon: ImageVector, title: String, text: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
        androidx.compose.foundation.layout.Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) }
        HGap()
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Muted(text)
        }
    }
}

/** Shown once, the first time Purrse opens: the cover photo if there is one, otherwise the drawn background. */
@Composable
private fun WelcomePage(onStart: () -> Unit, onRestore: () -> Unit) {
    val context = LocalContext.current
    val covers = remember { com.thangkieu.purrse.data.Covers.get(context) }
    val state by covers.store.state.collectAsStateWithLifecycle(CoverState())
    val cfg = LocalConfiguration.current
    val loaded = rememberLoadedCover(state.showing, covers.files, cfg.screenWidthDp.toFloat() / cfg.screenHeightDp)
    val accent = MaterialTheme.colorScheme.primary
    val white = Color.White
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(Color(0xFF00201C))) {
        val shown = loaded?.takeIf { state.showing != null }
        if (shown != null) HomeCoverPicture(shown, play = true, animate = false, slide = { false }, modifier = Modifier.fillMaxSize())
        else androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF9FDAFD), accent))))
        androidx.compose.foundation.layout.Box(
            Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0x40000000), 0.35f to Color(0x8C00201C), 0.7f to Color(0xEB00201C), 1f to Color(0xEB00201C))),
        )
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.Bottom),
        ) {
            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            androidx.compose.foundation.Image(
                painterResource(com.thangkieu.purrse.R.drawable.app_icon), "Purrse",
                Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)),
            )
            Column {
                Text("Welcome to Purrse", color = white, fontSize = 34.sp, lineHeight = 38.sp, fontWeight = FontWeight.SemiBold)
                Gap(8.dp)
                Text("All your accounts, money moves and spending in one place, from the alerts your banks already send.", color = white.copy(alpha = 0.9f))
            }
            WelcomePoint(LineIcons.Bell, "Reads your bank alerts", "Only from the bank apps you pick.")
            WelcomePoint(LineIcons.Lock, "No bank logins", "Purrse never asks for a bank password.")
            WelcomePoint(LineIcons.Phone, "Stays on this phone", "Back up to your own Google Drive if you want.")
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Button(
                    onClick = onStart, modifier = Modifier.fillMaxWidth().height(52.dp), shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(containerColor = white, contentColor = Color(0xFF0B4F4A)),
                ) { Text("Get started", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
                TextButton(onClick = onRestore) { Text("Restore from Google Drive", color = white, fontWeight = FontWeight.SemiBold) }
                Credit(onDark = true)
            }
        }
    }
}

@Composable
private fun WelcomePoint(icon: ImageVector, title: String, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        androidx.compose.foundation.layout.Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
        HGap()
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(text, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun PlanQuickAdd(repo: Repo, s: Store) {
    var from by remember { mutableStateOf<String?>(null) }
    var to by remember { mutableStateOf<String?>(null) }
    var amount by remember { mutableStateOf("") }
    var day by remember { mutableStateOf("25") }
    if (s.accounts.isEmpty()) { Muted("Add an account first."); return }
    SectionCard(title = "Add a move") {
        PickField("From", listOf(Pick<String?>(null, "Salary")) + accountPicks(s).map { Pick<String?>(it.value, it.label, it.icon, it.color) }, from, { from = it })
        Gap(8.dp)
        PickField("To", accountPicks(s).filter { it.value != from }, to, { to = it })
        Gap(8.dp)
        AmountField(amount, { amount = it })
        Gap(8.dp)
        PickField("Around which day", (1..31).map { Pick(it.toString(), ordinal(it)) }, day, { day = it })
        Gap(8.dp)
        FilledTonalButton(
            enabled = to != null && Money.parse(amount) != null && day.toIntOrNull() in 1..31,
            onClick = {
                val m = com.thangkieu.purrse.core.PlannedMove(Repo.newId(), from, to!!, Money.parse(amount)!!, day.toInt(), if (from == null) "Salary" else "")
                repo.launchUpdate { it.copy(plan = it.plan + m) }
                amount = ""; to = null
            },
            shapes = ButtonDefaults.shapes(),
        ) { Text("Add move") }
    }
}
