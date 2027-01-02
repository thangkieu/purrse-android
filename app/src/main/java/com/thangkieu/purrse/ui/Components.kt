@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package com.thangkieu.purrse.ui

import androidx.compose.ui.draw.drawBehind
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.thangkieu.purrse.core.Defaults
import com.thangkieu.purrse.data.Repo
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Calendar
import java.util.Date
import java.util.Locale

val FieldShape = RoundedCornerShape(16.dp)

/** Cards are white on the paper background, and a soft grey inside the white sheets. */
val LocalCardColor = androidx.compose.runtime.compositionLocalOf<Color?> { null }

@Composable
fun cardColor(): Color = LocalCardColor.current ?: MaterialTheme.colorScheme.surfaceContainerLowest

/** Fields keep a white fill on paper, and stay white with an outline inside sheets. */
@Composable
fun fieldColor(): Color = MaterialTheme.colorScheme.surfaceContainerLowest

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = cardColor(),
    ) {
        Column(Modifier.padding(16.dp)) {
            if (title != null || trailing != null) {
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (title != null) Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    trailing?.invoke(this)
                }
            }
            content()
        }
    }
}

/** A letter on an expressive cookie shape, for shops. */
@Composable
fun Avatar(text: String, color: Color, size: Dp = 40.dp) {
    Box(
        Modifier.size(size).clip(MaterialShapes.Cookie9Sided.toShape()).background(color.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text.trim().take(1).uppercase().ifEmpty { "·" }, color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun Dot(color: Color, size: Dp = 10.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(color))
}

/** A row of connected toggle buttons, like the Spending / Transfer switch. */
@Composable
fun <T> Segmented(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        options.forEachIndexed { i, (value, label) ->
            ToggleButton(
                checked = value == selected,
                onCheckedChange = { onSelect(value) },
                modifier = Modifier.weight(1f),
                shapes = when (i) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                colors = androidx.compose.material3.ToggleButtonDefaults.toggleButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                    checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                // Shrinks to fit on narrow phones instead of cutting the word off.
                val c = androidx.compose.material3.LocalContentColor.current
                androidx.compose.foundation.text.BasicText(
                    label, maxLines = 1, style = MaterialTheme.typography.labelLarge.copy(color = c),
                    autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 14.sp),
                )
            }
        }
    }
}

/** A text field with Purrse's rounded corners. */
@Composable
fun Field(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboard: KeyboardType = KeyboardType.Text,
    minLines: Int = 1,
    placeholder: String? = null,
    multiLine: Boolean = minLines > 1,
) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, singleLine = !multiLine, minLines = minLines, maxLines = if (multiLine) 6 else 1,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard), shape = FieldShape, modifier = modifier.fillMaxWidth(),
        placeholder = placeholder?.let { { Text(it) } },
        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
            focusedContainerColor = fieldColor(), unfocusedContainerColor = fieldColor(),
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        ),
    )
}

@Composable
fun AmountField(value: String, onChange: (String) -> Unit, label: String = "Amount (S$)", modifier: Modifier = Modifier) {
    Field(value, { v -> onChange(v.filter { it.isDigit() || it == '.' || it == ',' }) }, label, modifier, KeyboardType.Decimal)
}

/** Looks like a field, opens something when tapped: a picker, a date dialog. */
@Composable
fun ButtonField(label: String, value: String, onClick: () -> Unit, modifier: Modifier = Modifier, leading: (@Composable () -> Unit)? = null, trailingIcon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Filled.ArrowDropDown) {
    Surface(
        onClick = onClick, shape = FieldShape, color = fieldColor(),
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp).border(1.dp, MaterialTheme.colorScheme.outline, FieldShape),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (leading != null) { leading(); HGap(10.dp) }
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(trailingIcon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** One choice in a full-screen picker. */
data class Pick<T>(val value: T, val label: String, val icon: String? = null, val color: String? = null, val sub: String? = null, val dot: Boolean = false)

/** A full-screen page over everything, with a close button, for pickers and search. */
@Composable
fun FullScreen(title: String, onClose: () -> Unit, actions: @Composable RowScope.() -> Unit = {}, content: @Composable (PaddingValues) -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        // The page's own window gets status bar icons that match its background.
        val dv = androidx.compose.ui.platform.LocalView.current
        val dark = LocalIsDark.current
        androidx.compose.runtime.SideEffect {
            (dv.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window?.let { w ->
                androidx.core.view.WindowCompat.getInsetsController(w, dv).isAppearanceLightStatusBars = !dark
                androidx.core.view.WindowCompat.getInsetsController(w, dv).isAppearanceLightNavigationBars = !dark
            }
        }
        // A full-screen page is the paper background again, so cards on it are white even when it opens from a sheet.
        androidx.compose.runtime.CompositionLocalProvider(LocalCardColor provides null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(title) },
                    navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close") } },
                    actions = actions,
                )
            },
        ) { pad -> content(pad) }
        }
    }
}

@Composable
private fun <T> PickRow(p: Pick<T>, selected: Boolean, multi: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            p.dot -> Dot(parseColor(p.color ?: "#8C8577"), 14.dp)
            p.icon != null || p.color != null -> ItemIcon(p.icon, p.label, parseColor(p.color ?: "#8C8577"), 36.dp)
        }
        if (p.dot || p.icon != null || p.color != null) HGap()
        Column(Modifier.weight(1f)) {
            Text(p.label, style = MaterialTheme.typography.bodyLarge)
            p.sub?.let { Muted(it) }
        }
        if (multi) RoundCheck(selected, { onClick() })
        else if (selected) Icon(Icons.Filled.Check, "Chosen", tint = MaterialTheme.colorScheme.primary)
    }
}

/** The list inside a picker, with a search box once there are more than six choices. */
@Composable
fun <T> PickList(picks: List<Pick<T>>, isSelected: (T) -> Boolean, multi: Boolean, pad: PaddingValues, onAdd: (() -> Unit)? = null, addLabel: String = "New", onClick: (T) -> Unit) {
    var query by remember { mutableStateOf("") }
    val shown = picks.filter { query.isBlank() || it.label.contains(query, true) || (it.sub?.contains(query, true) ?: false) }
    LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 32.dp)) {
        if (picks.size > 6) item {
            OutlinedTextField(
                query, { query = it }, Modifier.fillMaxWidth().padding(4.dp, 0.dp, 4.dp, 8.dp), singleLine = true, shape = FieldShape,
                leadingIcon = { Icon(Icons.Filled.Search, null) }, placeholder = { Text("Search") },
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = fieldColor(), unfocusedContainerColor = fieldColor(), unfocusedBorderColor = MaterialTheme.colorScheme.outline),
            )
        }
        // The choices sit in one white card, like the rest of the app's lists.
        itemsIndexed(shown, key = { _, p -> p.value.toString() + p.label }) { i, p ->
            Box(
                Modifier.animateItem().listCard(i, shown.lastIndex),
            ) { PickRow(p, isSelected(p.value), multi) { onClick(p.value) } }
        }
        if (onAdd != null) item {
            TextButton(onClick = onAdd, modifier = Modifier.padding(top = 4.dp)) { Icon(Icons.Filled.Add, null); HGap(6.dp); Text(addLabel) }
        }
    }
}

/** A field that opens a full-screen list to pick one. */
@Composable
fun <T> PickField(
    label: String,
    picks: List<Pick<T>>,
    selected: T?,
    onPick: (T) -> Unit,
    modifier: Modifier = Modifier,
    title: String = label,
    empty: String = "Choose",
    onAdd: (() -> Unit)? = null,
    addLabel: String = "New",
    /** True to always open as a menu under the field, for a fixed list that needs no search. */
    menu: Boolean = false,
) {
    var open by remember { mutableStateOf(false) }
    val cur = picks.firstOrNull { it.value == selected }
    // A short list (six or fewer, nothing to add) opens as a menu under the field; longer ones open full screen.
    val small = menu || (picks.size <= 6 && onAdd == null)
    Box(modifier) {
        ButtonField(
            label, cur?.label ?: empty, { open = true }, Modifier,
            leading = cur?.takeIf { it.icon != null || it.color != null }?.let { c -> { if (c.dot) Dot(parseColor(c.color ?: "#8C8577"), 14.dp) else ItemIcon(c.icon, c.label, parseColor(c.color ?: "#8C8577"), 28.dp) } },
        )
        if (small) DropdownMenu(
            open, { open = false },
            shape = RoundedCornerShape(20.dp), containerColor = Color.White, tonalElevation = 0.dp, shadowElevation = 10.dp,
        ) {
            picks.forEach { p ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(p.label, style = MaterialTheme.typography.bodyLarge, color = Color(0xFF1F1D1A))
                            p.sub?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Color(0xFF6B665D)) }
                        }
                    },
                    leadingIcon = if (p.dot) ({ Dot(parseColor(p.color ?: "#8C8577"), 14.dp) }) else if (p.icon != null || p.color != null) ({ ItemIcon(p.icon, p.label, parseColor(p.color ?: "#8C8577"), 28.dp) }) else null,
                    trailingIcon = if (p.value == selected) ({ Icon(Icons.Filled.Check, "Chosen", tint = MaterialTheme.colorScheme.primary) }) else null,
                    onClick = { onPick(p.value); open = false },
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                )
            }
        }
    }
    if (open && !small) FullScreen(title, { open = false }) { pad ->
        PickList(picks, { it == selected }, false, pad, onAdd?.let { a -> { open = false; a() } }, addLabel) { onPick(it); open = false }
    }
}

/** A field that opens a full-screen list to tick several. */
@Composable
fun <T> MultiPickField(label: String, picks: List<Pick<T>>, selected: Set<T>, onChange: (Set<T>) -> Unit, empty: String = "Anything") {
    var open by remember { mutableStateOf(false) }
    ButtonField(label, if (selected.isEmpty()) empty else picks.filter { it.value in selected }.joinToString(", ") { it.label }, { open = true })
    if (open) FullScreen(label, { open = false }, actions = { TextButton(onClick = { open = false }) { Text("Done") } }) { pad ->
        PickList(picks, { it in selected }, true, pad) { v -> onChange(if (v in selected) selected - v else selected + v) }
    }
}

/** A date and time field using Material's own date and time pickers. */
@Composable
fun DateTimeField(label: String, time: Long, onChange: (Long) -> Unit, withTime: Boolean = true) {
    var step by remember { mutableStateOf(0) }
    val zone = ZoneId.systemDefault()
    val local = Instant.ofEpochMilli(time).atZone(zone).toLocalDateTime()
    val fmt = SimpleDateFormat(if (withTime) "EEE, d MMM yyyy · h:mm a" else "EEE, d MMM yyyy", Locale.getDefault())
    ButtonField(label, fmt.format(Date(time)), { step = 1 }, leading = { Icon(Icons.Filled.DateRange, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }, trailingIcon = Icons.Filled.ArrowDropDown)
    var pickedDate by remember { mutableStateOf(local.toLocalDate()) }
    if (step == 1) {
        // The date picker works in UTC days.
        val state = rememberDatePickerState(initialSelectedDateMillis = local.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { step = 0 },
            confirmButton = {
                TextButton(onClick = {
                    val d = state.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() } ?: local.toLocalDate()
                    pickedDate = d
                    if (withTime) step = 2 else { onChange(d.atTime(local.toLocalTime()).atZone(zone).toInstant().toEpochMilli()); step = 0 }
                }) { Text(if (withTime) "Next" else "OK") }
            },
            dismissButton = { TextButton(onClick = { step = 0 }) { Text("Cancel") } },
        ) { DatePicker(state) }
    }
    if (step == 2) {
        val state = rememberTimePickerState(local.hour, local.minute, false)
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { step = 0 },
            title = { Text("Time") },
            text = { TimePicker(state) },
            confirmButton = {
                TextButton(onClick = {
                    onChange(LocalDateTime.of(pickedDate, java.time.LocalTime.of(state.hour, state.minute)).atZone(zone).toInstant().toEpochMilli())
                    step = 0
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { step = 0 }) { Text("Cancel") } },
        )
    }
}

/** Pick an icon from the set, upload a picture, or use the first letters. */
@Composable
fun IconPickField(icon: String?, name: String, color: String, onChange: (String?) -> Unit) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) IconFiles.import(context, uri, Repo.newId())?.let { onChange(it) }
        open = false
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.clickable { open = true }) { ItemIcon(icon, name.ifBlank { "?" }, parseColor(color), 80.dp) }
        Gap(8.dp)
        FilledTonalButton(onClick = { open = true }, shapes = ButtonDefaults.shapes()) { Text("Change icon") }
    }
    val repo = remember { Repo.get(context) }
    val s by repo.store.collectAsState()
    var store by remember { mutableStateOf(false) }
    val added = s.settings.iconPacks
    if (open) FullScreen("Icon", { open = false }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            // The Icons Store: every set, with the ones added so far shown below.
            Surface(onClick = { store = true }, shape = RoundedCornerShape(24.dp), color = cardColor(), modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                        Icon(LineIcons.Store, null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                    HGap(14.dp)
                    Column(Modifier.weight(1f)) {
                        Text("Icons Store", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        Muted("${IconSet.packs.size} sets · ${IconSet.packs.count { it.id in added }} downloaded")
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Gap(12.dp)
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, shapes = ButtonDefaults.shapes()) { Text("Upload a picture") }
                TextButton(onClick = { onChange(null); open = false }) { Text("Use letters") }
            }
            Gap(8.dp)
            LazyVerticalGrid(GridCells.Adaptive(76.dp), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconSet.packs.filter { it.id in added }.forEach { pack ->
                    item(key = "h-${pack.id}", span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                        Text(pack.name, Modifier.padding(start = 4.dp, top = 4.dp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    items(IconSet.inPack(pack.id), key = { it.name }) { si ->
                        val chosen = icon == "set:${si.name}"
                        Column(
                            Modifier.clip(RoundedCornerShape(16.dp)).background(cardColor()).clickable { onChange("set:${si.name}"); open = false }
                                .then(if (chosen) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp)) else Modifier).padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            ItemIcon("set:${si.name}", si.label, MaterialTheme.colorScheme.primary, 56.dp)
                            Text(si.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
    if (store) FullScreen("Icons Store", { store = false }) { pad ->
        IconsStore(added, Modifier.padding(pad)) { id, add ->
            repo.launchUpdate { st -> st.copy(settings = st.settings.copy(iconPacks = if (add) (st.settings.iconPacks + id).distinct() else st.settings.iconPacks - id)) }
        }
    }
}

/**
 * Every icon set, each with a preview and a Download button. Sets ship inside Purrse, so Download only adds the set to
 * the picker. Removing one keeps its icons on any category or account already using them.
 */
@Composable
private fun IconsStore(added: List<String>, modifier: Modifier, onSet: (String, Boolean) -> Unit) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Muted("Download a set to use its icons. Sets are built into Purrse, so this works offline.")
        IconSet.packs.forEach { pack ->
            val icons = IconSet.inPack(pack.id)
            val on = pack.id in added
            SectionCard {
                Text(pack.name, style = MaterialTheme.typography.titleMedium)
                Muted("${icons.size} icons · ${pack.about}")
                Gap(10.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    icons.take(5).forEach { ItemIcon("set:${it.name}", it.label, MaterialTheme.colorScheme.primary, 44.dp) }
                }
                Gap(12.dp)
                when {
                    on && pack.builtIn -> Text("✓ Downloaded", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                    on -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("✓ Downloaded", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                        HGap(12.dp)
                        TextButton(onClick = { onSet(pack.id, false) }) { Text("Remove") }
                    }
                    else -> Button(onClick = { onSet(pack.id, true) }, shapes = ButtonDefaults.shapes()) { Text("Download") }
                }
            }
        }
    }
}

@Composable
fun ColorPicker(selected: String, onPick: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Defaults.colors.forEach { hex ->
            val c = parseColor(hex)
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(c)
                    .then(if (hex.equals(selected, true)) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                    .clickable { onPick(hex) },
            )
        }
    }
}

/** A wavy bar for limits and goals. Coral when over. */
@Composable
fun ProgressLine(fraction: Float, over: Boolean = false, modifier: Modifier = Modifier) {
    LinearWavyProgressIndicator(
        progress = { fraction.coerceIn(0f, 1f) },
        modifier = modifier.fillMaxWidth().height(10.dp),
        color = if (over) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
    )
}

@Composable
fun Label(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier.padding(top = 12.dp, bottom = 6.dp))
}

@Composable
fun Muted(text: String, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

/** A balance hidden with the eye button: the currency's symbol and dots. */
fun masked(code: String = com.thangkieu.purrse.core.Currencies.SGD) = "${com.thangkieu.purrse.core.Currencies.of(code).symbol} •••••"

@Composable
fun Gap(h: Dp = 12.dp) = Spacer(Modifier.height(h))

@Composable
fun HGap(w: Dp = 12.dp) = Spacer(Modifier.width(w))


/** "Today, 8:12 AM", "Yesterday", "29 Dec". */
fun whenText(time: Long, now: Long = System.currentTimeMillis()): String {
    val a = Calendar.getInstance().apply { timeInMillis = time }
    val b = Calendar.getInstance().apply { timeInMillis = now }
    val sameYear = a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
    val dayDiff = if (sameYear) b.get(Calendar.DAY_OF_YEAR) - a.get(Calendar.DAY_OF_YEAR) else 99
    val clock = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(time))
    return when (dayDiff) {
        0 -> "Today, $clock"
        1 -> "Yesterday, $clock"
        else -> SimpleDateFormat(if (sameYear) "d MMM" else "d MMM yyyy", Locale.getDefault()).format(Date(time))
    }
}

fun updatedText(time: Long?): String = if (time == null) "No updates yet" else "Updated ${whenText(time).replaceFirstChar { it.lowercase() }}"

/** One row of a list drawn as a single white card: the first row rounds the top, the last rounds the bottom. */
@Composable
fun Modifier.listCard(index: Int, lastIndex: Int): Modifier {
    val top = if (index == 0) 24.dp else 0.dp
    val bottom = if (index == lastIndex) 24.dp else 0.dp
    val line = MaterialTheme.colorScheme.outlineVariant
    return fillMaxWidth()
        .background(cardColor(), RoundedCornerShape(top, top, bottom, bottom))
        // A thin line between rows, inset from the card's sides.
        .drawBehind {
            if (index > 0) {
                val inset = 16.dp.toPx()
                drawLine(line, androidx.compose.ui.geometry.Offset(inset, 0f), androidx.compose.ui.geometry.Offset(size.width - inset, 0f), 1.dp.toPx())
            }
        }
        .padding(horizontal = 6.dp)
        .padding(top = if (index == 0) 6.dp else 0.dp, bottom = if (index == lastIndex) 6.dp else 0.dp)
}
