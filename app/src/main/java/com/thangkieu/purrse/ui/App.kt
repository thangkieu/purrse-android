@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.thangkieu.purrse.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.filled.Share
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thangkieu.purrse.R
import com.thangkieu.purrse.core.Money
import com.thangkieu.purrse.core.format
import com.thangkieu.purrse.core.short
import com.thangkieu.purrse.core.Store
import com.thangkieu.purrse.core.TxKind
import com.thangkieu.purrse.data.Covers
import com.thangkieu.purrse.data.Repo
import kotlinx.coroutines.launch
import uk.purrspective.covers.CoverMessages
import uk.purrspective.covers.CoverState
import uk.purrspective.covers.CoverTap
import uk.purrspective.covers.CoversScreen
import uk.purrspective.covers.HomeCoverPicture
import uk.purrspective.covers.coverTouch
import uk.purrspective.covers.homeCoverHeight
import uk.purrspective.covers.rememberLoadedCover
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

sealed interface Screen {
    data object Main : Screen
    data object Inbox : Screen
    /** Teach a waiting alert, or edit a saved wording when [patternId] is set. */
    data class Teach(val alertId: String?, val patternId: String? = null) : Screen
    data object Search : Screen
    data object Settings : Screen
    data object Accounts : Screen
    data class AccountEdit(val id: String?) : Screen
    data object Categories : Screen
    data object Repeats : Screen
    data class RepeatEdit(val id: String?) : Screen
    data object Plan : Screen
    data object Goals : Screen
    data object Alerts : Screen
    data object BankApps : Screen
    data object Patterns : Screen
    data object Data : Screen
    data object Covers : Screen
    data class AccountDetail(val id: String) : Screen
    /** Spending by category in a month, as "2027-01". */
    data class CategorySpend(val ym: String) : Screen
    data class CategoryTxs(val catId: String?, val ym: String) : Screen
    data object Rates : Screen
}

class Nav(val push: (Screen) -> Unit, val back: () -> Unit)

/** What the app shows over the main tabs. */
sealed interface Sheet {
    data class TxDetail(val id: String) : Sheet
    data object Add : Sheet
    /** This month against the same days last month. */
    data class Compare(val ym: String) : Sheet
}

@Composable
fun PurrseApp(openTx: String?, onOpened: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { Repo.get(context) }
    val s by repo.store.collectAsStateWithLifecycle()
    val holder = rememberSaveableStateHolder()
    val stack = remember { mutableStateListOf<Screen>(Screen.Main) }
    // Pages slide in from the right when opened, and back out to the right when closed.
    val forward = remember { mutableStateOf(true) }
    val nav = remember {
        Nav(
            push = { forward.value = true; stack.add(it) },
            back = { if (stack.size > 1) { forward.value = false; holder.removeState(stack.removeAt(stack.lastIndex).toString()) } },
        )
    }
    val appSnack = remember { SnackbarHostState() }
    val appScope = rememberCoroutineScope()
    val appToast: (String) -> Unit = { msg -> appScope.launch { appSnack.showSnackbar(msg) } }
    var sheet by remember { mutableStateOf<Sheet?>(null) }

    LaunchedEffect(openTx) {
        if (openTx != null) {
            while (stack.size > 1) holder.removeState(stack.removeAt(stack.lastIndex).toString())
            when (openTx) {
                com.thangkieu.purrse.MainActivity.INBOX -> { sheet = null; stack.add(Screen.Inbox) }
                com.thangkieu.purrse.MainActivity.ADD -> sheet = Sheet.Add
                else -> sheet = Sheet.TxDetail(openTx)
            }
            onOpened()
        }
    }

    // Light status bar icons over the cover; dark ones on the paper background of inner screens.
    val dark = LocalIsDark.current
    // The welcome page is shown once, over the cover, before the setup steps.
    var welcomed by rememberSaveable { mutableStateOf(false) }
    val onCover = (s.settings.setupDone && stack.last() == Screen.Main) || (!s.settings.setupDone && !welcomed)
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
        androidx.core.view.WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !dark && !onCover
        // Dark back, home and recents buttons on the light app, whatever the phone's own theme is.
        androidx.core.view.WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !dark
    }

    if (!s.settings.setupDone) {
        SetupFlow(repo, s, welcomed, onWelcomed = { welcomed = true })
        return
    }

    BackHandler(enabled = stack.size > 1) { nav.back() }

    val openTxSheet: (String) -> Unit = { sheet = Sheet.TxDetail(it) }
    Box(Modifier.fillMaxSize()) {
    AnimatedContent(
        targetState = stack.last(),
        transitionSpec = {
            if (forward.value) (slideInHorizontally(tween(300)) { it } togetherWith (slideOutHorizontally(tween(300)) { -it / 4 } + fadeOut(tween(300))))
            else ((slideInHorizontally(tween(300)) { -it / 4 } + fadeIn(tween(300))) togetherWith slideOutHorizontally(tween(300)) { it })
        },
        label = "screen",
    ) { screen ->
        // Each screen keeps its own scroll position and fields while a screen on top of it is open.
        holder.SaveableStateProvider(screen.toString()) {
            when (screen) {
                Screen.Main -> MainScreen(repo, s, nav, sheet) { sheet = it }
                Screen.Inbox -> InboxScreen(repo, s, nav)
                is Screen.Teach -> TeachScreen(repo, s, nav, screen.alertId, screen.patternId)
                Screen.Search -> SearchScreen(s, nav) { sheet = Sheet.TxDetail(it); nav.back() }
                Screen.Settings -> SettingsScreen(repo, s, nav)
                Screen.Accounts -> AccountsSettings(repo, s, nav)
                is Screen.AccountEdit -> AccountEditScreen(repo, s, nav, screen.id)
                Screen.Categories -> CategoriesScreen(repo, s, nav)
                Screen.Repeats -> RepeatsScreen(repo, s, nav)
                is Screen.RepeatEdit -> RepeatEditScreen(repo, s, nav, screen.id)
                Screen.Plan -> PlanScreen(repo, s, nav)
                Screen.Goals -> GoalsScreen(repo, s, nav)
                Screen.Alerts -> AlertsSettings(repo, s, nav)
                Screen.BankApps -> BankAppsScreen(repo, s, nav)
                Screen.Patterns -> PatternsScreen(repo, s, nav)
                Screen.Data -> DataScreen(repo, s, nav)
                Screen.Covers -> CoversPage(nav)
                is Screen.AccountDetail -> AccountDetailScreen(repo, s, screen.id, nav, appToast, openTxSheet)
                is Screen.CategorySpend -> CategorySpendScreen(repo, s, screen.ym, nav)
                is Screen.CategoryTxs -> CategoryTxsScreen(repo, s, screen.catId, screen.ym, nav, openTxSheet)
                Screen.Rates -> RatesScreen(repo, s, nav, appToast)
            }
        }
    }
    SnackbarHost(appSnack, Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp))
    }

    when (val sh = sheet) {
        null -> {}
        is Sheet.TxDetail -> TxSheet(repo, s, sh.id, appToast) { sheet = null }
        Sheet.Add -> AddSheet(repo, s, appToast) { sheet = null }
        is Sheet.Compare -> CompareSheet(monthCompare(repo, s, YearMonth.parse(sh.ym))) { sheet = null }
    }
}

private enum class Tab(val label: String) { ACCOUNTS("Accounts"), TRANSACTIONS("Transactions"), FLOW("Money flow"), SETTINGS("Settings") }

@Composable
fun MainScreen(repo: Repo, s: Store, nav: Nav, sheet: Sheet?, setSheet: (Sheet?) -> Unit) {
    val context = LocalContext.current
    val covers = remember { Covers.get(context) }
    // Purrse opens on the Transactions tab; Back and rotation keep whichever tab you were on.
    var tab by rememberSaveable { mutableStateOf(Tab.TRANSACTIONS) }
    var ymText by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    val ym = YearMonth.parse(ymText)
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val toast: (String) -> Unit = { msg -> scope.launch { snack.showSnackbar(msg) } }
    covers.onMessage = toast
    CoverMessages(covers.controller, snack)
    val tabs = rememberSaveableStateHolder()

    // The cover folds with the scroll to a slim bar, and opens again when the list is back at the top.
    val density = LocalDensity.current
    val screenH = LocalConfiguration.current.screenHeightDp
    val maxH = homeCoverHeight(screenH, false)
    val minH = 64.dp + androidx.compose.foundation.layout.WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val range = with(density) { (maxH - minH).toPx() }.coerceAtLeast(1f)
    var folded by rememberSaveable { mutableFloatStateOf(0f) }
    var fabShown by remember { mutableStateOf(true) }
    val fold = remember(range) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -2f) fabShown = false else if (available.y > 2f) fabShown = true
                if (available.y >= 0) return Offset.Zero
                val before = folded
                folded = (folded - available.y).coerceIn(0f, range)
                return Offset(0f, -(folded - before))
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y <= 0) return Offset.Zero
                val before = folded
                folded = (folded - available.y).coerceIn(0f, range)
                return Offset(0f, before - folded)
            }
        }
    }
    val progress = (folded / range).coerceIn(0f, 1f)

    Scaffold(
        modifier = Modifier.nestedScroll(fold),
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                @Composable
                fun item(t: Tab, icon: androidx.compose.ui.graphics.vector.ImageVector, ring: Boolean = false) = NavigationBarItem(
                    selected = tab == t, onClick = { tab = t }, label = { Text(t.label, maxLines = 1) },
                    icon = {
                        // A thin loading ring around the icon while a Drive backup is being saved.
                        Box(contentAlignment = Alignment.Center) {
                            Icon(icon, if (ring) "Backing up to Google Drive" else null)
                            if (ring) androidx.compose.material3.CircularProgressIndicator(Modifier.size(32.dp), strokeWidth = 2.dp)
                        }
                    },
                )
                val ctx = androidx.compose.ui.platform.LocalContext.current
                val backingUp by remember { com.thangkieu.purrse.data.DriveBackup.get(ctx).backingUp }.collectAsStateWithLifecycle()
                item(Tab.ACCOUNTS, LineIcons.Wallet)
                item(Tab.TRANSACTIONS, LineIcons.List)
                item(Tab.FLOW, LineIcons.Flow)
                item(Tab.SETTINGS, LineIcons.Gear, ring = backingUp)
            }
        },
        // Add floats over the list, icon only, so the bar keeps four roomy tabs.
        // It hides while you scroll down and on Settings, so it doesn't cover what you're reading.
        floatingActionButton = {
            androidx.compose.animation.AnimatedVisibility(
                visible = fabShown && tab != Tab.SETTINGS,
                enter = androidx.compose.animation.scaleIn() + fadeIn(),
                exit = androidx.compose.animation.scaleOut() + fadeOut(),
            ) {
                androidx.compose.material3.FloatingActionButton(
                    onClick = { setSheet(Sheet.Add) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(18.dp),
                ) { Icon(LineIcons.Plus, "Add a transaction") }
            }
        },
        snackbarHost = { SnackbarHost(snack) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            val headerH = with(density) { (maxH.toPx() - folded).toDp() }
            val p = repo.ledger.period(ym)
            val (label, value) = when (tab) {
                Tab.ACCOUNTS -> (if (s.accounts.any { it.currency != com.thangkieu.purrse.core.Currencies.SGD }) "Across all accounts, in SGD" else "Across all accounts (estimated)") to (if (s.settings.hideBalances) masked() else Money.format(repo.ledger.total(s)))
                Tab.TRANSACTIONS -> "Spent in ${monthName(ym)}" to Money.format(repo.ledger.spent(s, p))
                Tab.FLOW -> "Moved in ${monthName(ym)}" to Money.format(s.txs.filter { it.kind == TxKind.TRANSFER && it.time >= p.start && it.time < p.end }.sumOf { repo.ledger.sgd(s, it) })
                Tab.SETTINGS -> "Settings" to "${s.accounts.size} accounts"
            }
            CoverHeader(
                covers = covers, height = headerH, progress = progress, folded = folded,
                label = label, value = value, ym = null, inboxCount = s.inbox.size,
                hidden = if (tab == Tab.ACCOUNTS) s.settings.hideBalances else null,
                onHide = { repo.launchUpdate { st -> st.copy(settings = st.settings.copy(hideBalances = !st.settings.hideBalances)) } },
                onPrev = { ymText = ym.minusMonths(1).toString() },
                onNext = { if (ym < YearMonth.now()) ymText = ym.plusMonths(1).toString() },
                onSearch = { nav.push(Screen.Search) }, onInbox = { nav.push(Screen.Inbox) },
                onCovers = { nav.push(Screen.Covers) },
            )
            // The months sit in a row under the cover, newest on the right; swipe for earlier ones.
            if (tab != Tab.SETTINGS) MonthRow(ym) { ymText = it.toString() }
            AnimatedContent(
                targetState = tab,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                    (slideInHorizontally(tween(260)) { it / 6 * dir } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(200)) { -it / 6 * dir } + fadeOut(tween(160)))
                },
                label = "tab",
            ) { t ->
                tabs.SaveableStateProvider(t.name) {
                    val mod = Modifier.fillMaxSize()
                    when (t) {
                        Tab.ACCOUNTS -> AccountsTab(repo, s, ym, nav, setSheet, mod)
                        Tab.TRANSACTIONS -> SpendingTab(repo, s, ym, nav, setSheet, toast, mod)
                        Tab.FLOW -> FlowsTab(repo, s, ym, setSheet, toast, mod)
                        Tab.SETTINGS -> SettingsList(repo, s, nav, mod)
                    }
                }
            }
        }
    }
}

/**
 * The cover photo at the top: a tap shows the next cover, a long press opens the covers screen. With no cover,
 * Purrse's own background shows. Words sit on a dark tint so they read on any picture, and once folded the bar
 * turns solid accent so the words stay readable over anything.
 */
@Composable
private fun CoverHeader(
    covers: Covers,
    height: androidx.compose.ui.unit.Dp,
    progress: Float,
    folded: Float,
    label: String,
    value: String,
    ym: YearMonth?,
    inboxCount: Int,
    /** Whether balances are hidden, or null where there's no eye button (every tab but Accounts). */
    hidden: Boolean?,
    onHide: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSearch: () -> Unit,
    onInbox: () -> Unit,
    onCovers: () -> Unit,
) {
    val state by covers.store.state.collectAsStateWithLifecycle(CoverState())
    val width = LocalConfiguration.current.screenWidthDp.toFloat()
    val fullH = homeCoverHeight(LocalConfiguration.current.screenHeightDp, false)
    val loaded = rememberLoadedCover(state.showing, covers.files, width / fullH.value)
    var slide by remember { mutableStateOf(false) }
    val white = Color.White
    val density = LocalDensity.current
    // The picture moves at half speed, but never so far that it leaves a gap under the bar.
    val parallax = with(density) { (folded / 2f).coerceAtMost((fullH - height).toPx().coerceAtLeast(0f)) }
    val accent = MaterialTheme.colorScheme.primary
    Box(Modifier.fillMaxWidth().height(height).clipToBounds().background(Color(0xFF00201C))) {
        // The picture keeps its full height even while the bar is folded, so it still fills the slim bar.
        // A plain height() would be squeezed to the folded bar's height and leave a dark band under the status bar.
        Box(
            Modifier.fillMaxWidth().wrapContentHeight(align = Alignment.Top, unbounded = true).height(fullH).graphicsLayer { translationY = -parallax }
                .coverTouch(
                    tapLabel = "Next cover",
                    onTap = if (progress < 0.4f) ({
                        when {
                            state.style.tap == CoverTap.NOTHING -> {}
                            state.covers.size <= 1 || state.style.tap == CoverTap.COVERS -> onCovers()
                            else -> { slide = true; covers.controller.showNext() }
                        }
                    }) else null,
                    holdLabel = "Open covers",
                    onHold = onCovers,
                    nextLabel = "Next cover",
                    onNext = if (state.covers.size > 1) ({ slide = true; covers.controller.showNext() }) else null,
                ),
        ) {
            val shown = loaded?.takeIf { state.showing != null }
            if (shown != null) {
                HomeCoverPicture(shown, play = progress < 0.6f, animate = true, slide = { slide.also { slide = false } }, modifier = Modifier.fillMaxSize())
            } else {
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF9FDAFD), accent))))
            }
            val tint = (shown?.shade ?: 0.5f).coerceIn(0.5f, 0.9f)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x80000000), Color(0xFF00201C).copy(alpha = tint * 0.75f)))))
            if (state.style.dim > 0f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = state.style.dim)))
        }
        // Folded: the cover stays behind the slim bar, under a darker tint so the words stay readable.
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = ((progress - 0.4f) / 0.5f).coerceIn(0f, 1f) }.background(Color.Black.copy(alpha = 0.35f)))
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().height(64.dp).padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).graphicsLayer { alpha = ((progress - 0.55f) / 0.35f).coerceIn(0f, 1f) }) {
                    if (progress > 0.5f) {
                        Text(label, color = white.copy(alpha = 0.9f), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        Text(value, color = white, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
                if (hidden != null) IconButton(onClick = onHide) {
                    Icon(if (hidden) LineIcons.EyeOff else LineIcons.Eye, if (hidden) "Show balances" else "Hide balances", tint = white)
                }
                IconButton(onClick = onSearch) { Icon(Icons.Filled.Search, "Search", tint = white) }
                IconButton(onClick = onInbox) {
                    BadgedBox(badge = { if (inboxCount > 0) Badge { Text("$inboxCount") } }) { Icon(Icons.Filled.Notifications, "Alerts to check", tint = white) }
                }
            }
            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, bottom = 10.dp).graphicsLayer { alpha = (1f - progress * 1.6f).coerceIn(0f, 1f) },
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(label, color = white.copy(alpha = 0.9f), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    // Big as the room allows: 42 for most totals, smaller only for long ones.
                    Text(
                        value, maxLines = 1, color = white, fontWeight = FontWeight.SemiBold,
                        fontSize = when { value.length <= 11 -> 42.sp; value.length <= 13 -> 36.sp; else -> 30.sp },
                        lineHeight = 46.sp, letterSpacing = (-0.5).sp, softWrap = false,
                    )
                }
                if (ym != null) {
                    IconButton(onClick = onPrev) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous month", tint = white) }
                    Text(ym.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)), color = white, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(bottom = 14.dp))
                    IconButton(onClick = onNext, enabled = ym < YearMonth.now()) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next month", tint = if (ym < YearMonth.now()) white else white.copy(alpha = 0.4f)) }
                }
            }
        }
    }
}

/** The last 24 months as chips, newest on the right. The picked one is filled with the accent. */
@Composable
private fun MonthRow(ym: YearMonth, onPick: (YearMonth) -> Unit) {
    val now = YearMonth.now()
    val months = (0 until 24).map { now.minusMonths(it.toLong()) }
    val state = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(Unit) { months.indexOf(ym).takeIf { it > 2 }?.let { state.scrollToItem(it - 2) } }
    androidx.compose.foundation.lazy.LazyRow(
        Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 2.dp),
        state = state, reverseLayout = true,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
    ) {
        items(months.size, key = { months[it].toString() }) { i ->
            val m = months[i]
            val on = m == ym
            val text = if (m.monthValue == 1 || m == now) m.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)) else m.format(DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH))
            androidx.compose.material3.Surface(
                onClick = { onPick(m) }, shape = RoundedCornerShape(50),
                color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest,
            ) {
                Text(
                    text, Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
                    color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** The shared covers screen: add, order, place, dim, blur and when they change. */
@Composable
fun CoversPage(nav: Nav) {
    val context = LocalContext.current
    val covers = remember { Covers.get(context) }
    val state by covers.store.state.collectAsStateWithLifecycle(CoverState())
    val width = LocalConfiguration.current.screenWidthDp.toFloat()
    val aspect = width / homeCoverHeight(LocalConfiguration.current.screenHeightDp, false).value
    val loaded = rememberLoadedCover(state.showing, covers.files, aspect)
    CoversScreen(state, loaded, aspect, covers.files, covers.controller, onBack = nav.back)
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
