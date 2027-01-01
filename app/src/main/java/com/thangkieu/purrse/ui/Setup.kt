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
 * First-time setup: alert access, accounts and cards, then the monthly plan. Everything here can be changed later
 * in Settings, so every step after the first can be skipped.
 */
@Composable
fun SetupFlow(repo: Repo, s: Store) {
    val context = LocalContext.current
    var step by rememberSaveable { mutableIntStateOf(0) }
    var addingAccount by remember { mutableStateOf(false) }
    var pickingApps by remember { mutableStateOf(false) }
    var access by remember { mutableStateOf(AlertListener.hasAccess(context)) }
    LifecycleResumeEffect(Unit) { access = AlertListener.hasAccess(context); onPauseOrDispose {} }
    val notifyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val steps = 4
    val noNav = Nav(push = {}, back = { addingAccount = false; pickingApps = false })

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
        androidx.compose.material3.Surface(color = MaterialTheme.colorScheme.surface) {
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
            LinearWavyProgressIndicator(progress = { (step + 1f) / steps }, modifier = Modifier.fillMaxWidth())
            Muted("Step ${step + 1} of $steps")
            when (step) {
                0 -> {
                    Text("Welcome to Purrse", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                    Text("Purrse reads the alerts your banks already send, so you can see all your accounts, moves and spending in one place. No bank logins, and your data stays on this phone.")
                    SectionCard(title = "Let Purrse read notifications") {
                        Text(if (access) "Notification access is on." else "Purrse needs notification access to read bank alerts. It only reads the bank apps you pick.")
                        Gap(8.dp)
                        if (!access) {
                            Button(onClick = { context.startActivity(Intent(AndroidSettings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }, shapes = ButtonDefaults.shapes()) { Text("Turn it on") }
                            Gap(8.dp)
                            Muted("Installed from a file? Android may say the setting is restricted. Open App info, tap ⋮ at the top right, choose Allow restricted settings, then try again.")
                            TextButton(onClick = { context.startActivity(Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))) }) { Text("Open App info") }
                        }
                    }
                    SectionCard(title = "Pick your bank apps") {
                        Text(if (s.settings.alertApps.isEmpty()) "Purrse reads notifications only from the apps you pick, and never from any other app." else "${s.settings.alertApps.size} picked. Purrse reads only these.")
                        Gap(8.dp)
                        FilledTonalButton(onClick = { pickingApps = true }, shapes = ButtonDefaults.shapes()) { Text(if (s.settings.alertApps.isEmpty()) "Pick bank apps" else "Change") }
                    }
                    if (Build.VERSION.SDK_INT >= 33) SectionCard(title = "Recurring reminders") {
                        Text("Purrse lets you know when it adds a monthly or yearly recurring payment.")
                        Gap(8.dp)
                        FilledTonalButton(onClick = { notifyPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }, shapes = ButtonDefaults.shapes()) { Text("Allow notifications") }
                    }
                }
                1 -> {
                    Text("Your accounts and cards", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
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
                    Text("Salary and usual moves", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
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
                    Text("You're set", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                    Text("Purrse reads only the bank apps you picked. If it can't read a notification yet, the alert waits in Alerts to check, where you tap the amount and the shop once to teach it.")
                    Muted("To keep a copy, go to Settings > Backup file, restore and export and save the file somewhere safe.")
                    Credit()
                }
            }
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
