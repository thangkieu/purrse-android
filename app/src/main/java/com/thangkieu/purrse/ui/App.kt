@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.thangkieu.purrse.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thangkieu.purrse.core.Store
import com.thangkieu.purrse.data.Repo
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

sealed interface Screen {
    data object Main : Screen
    data object Inbox : Screen
    data class Teach(val alertId: String) : Screen
    data object Settings : Screen
    data object Accounts : Screen
    data class AccountEdit(val id: String?) : Screen
    data object Categories : Screen
    data object Repeats : Screen
    data class RepeatEdit(val id: String?) : Screen
    data object Plan : Screen
    data object Goals : Screen
    data object Alerts : Screen
    data object Patterns : Screen
    data object Data : Screen
}

class Nav(val push: (Screen) -> Unit, val back: () -> Unit)

/** What the app shows over the main tabs. */
sealed interface Sheet {
    data class TxDetail(val id: String) : Sheet
    data object Add : Sheet
    data class AccountDetail(val id: String) : Sheet
    data object Overview : Sheet
}

@Composable
fun PurrseApp(openTx: String?, onOpened: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { Repo.get(context) }
    val s by repo.store.collectAsStateWithLifecycle()
    val stack = remember { mutableStateListOf<Screen>(Screen.Main) }
    val nav = remember { Nav(push = { stack.add(it) }, back = { if (stack.size > 1) stack.removeAt(stack.lastIndex) }) }
    var sheet by remember { mutableStateOf<Sheet?>(null) }

    LaunchedEffect(openTx) {
        if (openTx != null) {
            while (stack.size > 1) stack.removeAt(stack.lastIndex)
            sheet = Sheet.TxDetail(openTx)
            onOpened()
        }
    }

    if (!s.settings.setupDone) {
        SetupFlow(repo, s)
        return
    }

    BackHandler(enabled = stack.size > 1) { nav.back() }

    val enter = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val exit = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    AnimatedContent(
        targetState = stack.last(),
        transitionSpec = { fadeIn(enter) togetherWith fadeOut(exit) },
        label = "screen",
    ) { screen ->
        when (screen) {
            Screen.Main -> MainScreen(repo, s, nav, sheet) { sheet = it }
            Screen.Inbox -> InboxScreen(repo, s, nav)
            is Screen.Teach -> TeachScreen(repo, s, nav, screen.alertId)
            Screen.Settings -> SettingsScreen(repo, s, nav)
            Screen.Accounts -> AccountsSettings(s, nav)
            is Screen.AccountEdit -> AccountEditScreen(repo, s, nav, screen.id)
            Screen.Categories -> CategoriesScreen(repo, s, nav)
            Screen.Repeats -> RepeatsScreen(repo, s, nav)
            is Screen.RepeatEdit -> RepeatEditScreen(repo, s, nav, screen.id)
            Screen.Plan -> PlanScreen(repo, s, nav)
            Screen.Goals -> GoalsScreen(repo, s, nav)
            Screen.Alerts -> AlertsSettings(repo, s, nav)
            Screen.Patterns -> PatternsScreen(repo, s, nav)
            Screen.Data -> DataScreen(repo, s, nav)
        }
    }
}

private enum class Tab(val label: String) { ACCOUNTS("Accounts"), SPENDING("Spending"), FLOWS("Flows") }

@Composable
fun MainScreen(repo: Repo, s: Store, nav: Nav, sheet: Sheet?, setSheet: (Sheet?) -> Unit) {
    var tab by rememberSaveable { mutableStateOf(Tab.ACCOUNTS) }
    var ymText by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    val ym = YearMonth.parse(ymText)
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val toast: (String) -> Unit = { msg -> scope.launch { snack.showSnackbar(msg) } }

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text("Purrse") },
                subtitle = {
                    Row {
                        Text(ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)))
                    }
                },
                actions = {
                    IconButton(onClick = { ymText = ym.minusMonths(1).toString() }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous month") }
                    IconButton(onClick = { ymText = ym.plusMonths(1).toString() }, enabled = ym < YearMonth.now()) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next month") }
                    IconButton(onClick = { nav.push(Screen.Inbox) }) {
                        BadgedBox(badge = { if (s.inbox.isNotEmpty()) Badge { Text("${s.inbox.size}") } }) {
                            Icon(Icons.Filled.Notifications, "Alerts to check")
                        }
                    }
                    IconButton(onClick = { nav.push(Screen.Settings) }) { Icon(Icons.Filled.Settings, "Settings") }
                },
                scrollBehavior = scroll,
            )
        },
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = {
                            Icon(
                                when (t) {
                                    Tab.ACCOUNTS -> Icons.Filled.AccountBox
                                    Tab.SPENDING -> Icons.Filled.ShoppingCart
                                    Tab.FLOWS -> Icons.AutoMirrored.Filled.List
                                },
                                null,
                            )
                        },
                        label = { Text(t.label) },
                    )
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { setSheet(Sheet.Add) }, icon = { Icon(Icons.Filled.Add, null) }, text = { Text("Add") })
        },
        snackbarHost = { SnackbarHost(snack) },
    ) { pad ->
        val mod = Modifier.padding(pad)
        when (tab) {
            Tab.ACCOUNTS -> AccountsTab(repo, s, ym, nav, setSheet, mod)
            Tab.SPENDING -> SpendingTab(repo, s, ym, setSheet, mod)
            Tab.FLOWS -> FlowsTab(repo, s, ym, setSheet, toast, mod)
        }
    }

    when (sheet) {
        null -> {}
        is Sheet.TxDetail -> TxSheet(repo, s, sheet.id, toast) { setSheet(null) }
        Sheet.Add -> AddSheet(repo, s, toast) { setSheet(null) }
        is Sheet.AccountDetail -> AccountSheet(repo, s, sheet.id, nav, toast, { setSheet(Sheet.TxDetail(it)) }) { setSheet(null) }
        Sheet.Overview -> OverviewSheet(repo, s, ym) { setSheet(null) }
    }
}

/** The top bar every inner screen uses. */
@Composable
fun BackBar(title: String, nav: Nav, actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {}) {
    TopAppBar(
        title = { Text(title) },
        navigationIcon = { IconButton(onClick = nav.back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
        actions = actions,
    )
}
