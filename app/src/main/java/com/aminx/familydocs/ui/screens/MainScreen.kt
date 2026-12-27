package com.aminx.familydocs.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.aminx.familydocs.ui.glassBar
import com.aminx.familydocs.ui.ambientColor
import com.aminx.familydocs.ui.rememberAmbientPhase
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import com.aminx.familydocs.ui.theme.TypeScale
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.aminx.familydocs.R
import com.aminx.familydocs.data.AppData
import com.aminx.familydocs.data.Doc
import com.aminx.familydocs.data.Person
import com.aminx.familydocs.data.Status
import com.aminx.familydocs.data.statusOf
import com.aminx.familydocs.share.ShareFormat
import com.aminx.familydocs.ui.AppViewModel
import com.aminx.familydocs.ui.Avatar
import com.aminx.familydocs.ui.CaptureDialog
import com.aminx.familydocs.ui.CountryField
import com.aminx.familydocs.data.Countries
import com.aminx.familydocs.ui.DocRow
import com.aminx.familydocs.ui.FdCard
import com.aminx.familydocs.ui.HomeHero
import com.aminx.familydocs.ui.bleedHorizontal
import com.aminx.familydocs.ui.findActivity
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.DisposableEffect
import androidx.core.view.WindowCompat
import com.aminx.familydocs.ui.IconSquare
import com.aminx.familydocs.ui.PersonCard
import com.aminx.familydocs.ui.Routes
import com.aminx.familydocs.ui.SectionTitle
import com.aminx.familydocs.ui.rememberCapture
import com.aminx.familydocs.ui.theme.LocalFd
import com.aminx.familydocs.ui.typeName
import java.time.LocalTime

@Composable
fun MainScreen(vm: AppViewModel, data: AppData, nav: NavController) {
    val fd = LocalFd.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showCapture by remember { mutableStateOf(false) }
    var needPerson by remember { mutableStateOf(false) }
    val capture = rememberCapture(vm) { nav.navigate(Routes.form()) }

    Box(Modifier.fillMaxSize().background(fd.bg)) {
        when (tab) {
            0 -> HomeTab(vm, data, nav) { tab = 1 }
            1 -> ExpiringTab(data, nav)
            2 -> ShareTab(vm, data)
            else -> SettingsTab(vm, data, nav)
        }
        if (vm.busy) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }

        // Floating glass navigation: content scrolls underneath it
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().height(72.dp)
                    .shadow(16.dp, RoundedCornerShape(32.dp), ambientColor = Color.Black, spotColor = Color.Black)
                    .glassBar(fd, RoundedCornerShape(32.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassTab(Modifier.weight(1f), tab == 0, if (tab == 0) Icons.Filled.Home else Icons.Outlined.Home, stringResource(R.string.tab_home)) { tab = 0 }
                GlassTab(Modifier.weight(1f), tab == 1, Icons.Outlined.Notifications, stringResource(R.string.tab_expiring)) { tab = 1 }
                Spacer(Modifier.width(72.dp))
                GlassTab(Modifier.weight(1f), tab == 2, Icons.Outlined.Share, stringResource(R.string.tab_share)) { tab = 2 }
                GlassTab(Modifier.weight(1f), tab == 3, Icons.Outlined.Settings, stringResource(R.string.tab_settings)) { tab = 3 }
            }
            Surface(
                onClick = { if (data.persons.isEmpty()) needPerson = true else showCapture = true },
                shape = RoundedCornerShape(24.dp), color = fd.accent, contentColor = fd.onAccent,
                shadowElevation = 8.dp,
                modifier = Modifier.align(Alignment.TopCenter).offset(y = (-16).dp).size(64.dp)
                    .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0f))), RoundedCornerShape(24.dp))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.DocumentScanner, stringResource(R.string.scan_document), modifier = Modifier.size(32.dp))
                }
            }
        }
    }
    if (showCapture) CaptureDialog(capture, onManual = { vm.startManual(); nav.navigate(Routes.form(manual = true)) }) { showCapture = false }
    if (needPerson) PersonDialog(data, null, onDismiss = { needPerson = false }) { name, rel, country ->
        needPerson = false
        vm.addPerson(name, rel, country) { showCapture = true }
    }
}

@Composable
private fun GlassTab(modifier: Modifier, selected: Boolean, icon: ImageVector, label: String, onClick: () -> Unit) {
    val fd = LocalFd.current
    Column(
        modifier.fillMaxHeight().clip(RoundedCornerShape(24.dp)).clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.clip(RoundedCornerShape(16.dp)).background(if (selected) fd.accent.copy(alpha = 0.18f) else Color.Transparent)
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) { Icon(icon, null, tint = if (selected) fd.accent else fd.muted, modifier = Modifier.size(24.dp)) }
        Spacer(Modifier.height(4.dp))
        Text(label, color = if (selected) fd.accent else fd.muted, style = TypeScale.xs, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
    }
}

@Composable
fun PersonDialog(data: AppData, person: Person?, onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    var name by remember { mutableStateOf(person?.fullName ?: "") }
    var rel by remember { mutableStateOf(person?.relation ?: "") }
    var country by remember { mutableStateOf(person?.primaryCountry ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (person == null) R.string.add_person else R.string.edit_person)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (person == null) Text(stringResource(R.string.add_person_hint), style = TypeScale.sm)
                OutlinedTextField(
                    name, { name = it }, label = { Text(stringResource(R.string.full_name)) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    rel, { rel = it }, label = { Text(stringResource(R.string.relation)) }, singleLine = true,
                    placeholder = { Text(stringResource(R.string.relation_hint)) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                CountryField(data, country, stringResource(R.string.primary_country)) { country = it }
                Text(stringResource(R.string.primary_country_hint), style = TypeScale.xs)
            }
        },
        confirmButton = { TextButton(onClick = { if (name.isNotBlank()) onSave(name, rel, country) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

private enum class Filter { ALL, SOON, EXPIRED }

@Composable
private fun HomeTab(vm: AppViewModel, data: AppData, nav: NavController, openExpiring: () -> Unit) {
    val fd = LocalFd.current
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(Filter.ALL) }
    var typeFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var addPerson by remember { mutableStateOf(false) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    val hour = LocalTime.now().hour
    val greeting = stringResource(
        when { hour < 12 -> R.string.good_morning; hour < 18 -> R.string.good_afternoon; else -> R.string.good_evening }
    )
    val usedTypes = data.docs.filter { !it.archived }.map { it.type }.distinct()
    val searching = query.isNotBlank() || filter != Filter.ALL || typeFilter != null
    val q = query.trim().lowercase()
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val ctxTypeNames = usedTypes.associateWith { typeName(data, it) } + data.docs.map { it.type }.distinct().associateWith { typeName(data, it) }
    val results = if (!searching) emptyList() else data.docs.filter { d ->
        if (d.archived) return@filter false
        val person = data.person(d.personId)?.fullName ?: ""
        val matchesQ = q.isEmpty() || person.lowercase().contains(q) || d.number.lowercase().contains(q) ||
            (ctxTypeNames[d.type] ?: "").lowercase().contains(q) ||
            (d.country.isNotBlank() && (Countries.name(d.country, locale).lowercase().contains(q) || d.country.lowercase() == q))
        val s = statusOf(d.expiry)
        val matchesF = when (filter) {
            Filter.ALL -> true
            Filter.SOON -> s == Status.SOON || s == Status.URGENT
            Filter.EXPIRED -> s == Status.EXPIRED
        }
        matchesQ && matchesF && (typeFilter == null || d.type == typeFilter)
    }.sortedWith(AppData.expiryOrder)

    val view = androidx.compose.ui.platform.LocalView.current
    val activity = androidx.compose.ui.platform.LocalContext.current.findActivity()
    val dark = vm.prefs.darkMode
    DisposableEffect(dark) {
        // The hero is navy in both themes, so status bar icons stay light while it shows
        val c = WindowCompat.getInsetsController(activity.window, view)
        c.isAppearanceLightStatusBars = false
        onDispose { c.isAppearanceLightStatusBars = !dark }
    }
    val worst = data.docs.filter { !it.archived && it.expiry != null }.minByOrNull { it.expiry!! }
        ?.let { statusOf(it.expiry) }?.takeIf { it != Status.VALID }
    val ambient = ambientColor(worst, fd)
    val phase = rememberAmbientPhase()
    Canvas(Modifier.fillMaxWidth().height(640.dp)) {
        val c = Offset(size.width * (0.5f + 0.15f * kotlin.math.sin(phase.value)), 340.dp.toPx())
        val r = size.width * 0.9f
        drawCircle(Brush.radialGradient(listOf(ambient.copy(alpha = if (fd.dark) 0.16f else 0.10f), Color.Transparent), center = c, radius = r), radius = r, center = c)
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 0.dp, bottom = 136.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Box(Modifier.bleedHorizontal(24.dp)) { HomeHero(data, greeting, onLock = { vm.lockNow() }, onOpen = openExpiring) } }
        item {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.search_hint)) },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = {
                    Row {
                        if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Outlined.Close, stringResource(R.string.clear)) }
                        IconButton(onClick = { showFilters = !showFilters }) {
                            Icon(Icons.Outlined.Tune, stringResource(R.string.filters), tint = if (showFilters || filter != Filter.ALL || typeFilter != null) fd.accent else fd.muted)
                        }
                    }
                },
                singleLine = true, shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = fd.surface, focusedContainerColor = fd.surface,
                    unfocusedBorderColor = fd.border
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (showFilters || filter != Filter.ALL || typeFilter != null) item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FdFilterChip(filter == Filter.ALL && typeFilter == null, stringResource(R.string.filter_all)) { filter = Filter.ALL; typeFilter = null } }
                item { FdFilterChip(filter == Filter.SOON, stringResource(R.string.filter_expiring)) { filter = if (filter == Filter.SOON) Filter.ALL else Filter.SOON } }
                item { FdFilterChip(filter == Filter.EXPIRED, stringResource(R.string.filter_expired)) { filter = if (filter == Filter.EXPIRED) Filter.ALL else Filter.EXPIRED } }
                items(usedTypes) { t ->
                    FdFilterChip(typeFilter == t, ctxTypeNames[t] ?: t) { typeFilter = if (typeFilter == t) null else t }
                }
            }
        }
        if (searching) {
            item { SectionTitle(stringResource(R.string.results_count, results.size)) }
            if (results.isEmpty()) item { Text(stringResource(R.string.no_results), color = fd.muted) }
            items(results, key = { it.id }) { d -> DocRow(data, d, showPerson = true) { nav.navigate(Routes.doc(d.id)) } }
        } else {
            item {
                SectionTitle(stringResource(R.string.family_members)) {
                    TextButton(onClick = { addPerson = true }) { Text("+ " + stringResource(R.string.add_person), fontWeight = FontWeight.Bold) }
                }
            }
            if (data.persons.isEmpty()) item {
                FdCard {
                    Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.empty_people_title), color = fd.ink, fontWeight = FontWeight.Bold, style = TypeScale.md)
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.empty_people_sub), color = fd.muted, style = TypeScale.sm)
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = { addPerson = true }) { Text(stringResource(R.string.add_person)) }
                    }
                }
            }
            val sorted = data.persons.sortedWith(compareBy({ data.nextExpiry(it.id)?.expiry == null }, { data.nextExpiry(it.id)?.expiry }))
            items(sorted, key = { it.id }) { p -> PersonCard(data, p) { nav.navigate(Routes.person(p.id)) } }
        }
    }
    if (addPerson) PersonDialog(data, null, onDismiss = { addPerson = false }) { n, r, c -> addPerson = false; vm.addPerson(n, r, c) }
}

@Composable
fun FdFilterChip(selected: Boolean, label: String, onClick: () -> Unit) {
    val fd = LocalFd.current
    FilterChip(
        selected = selected, onClick = onClick, label = { Text(label, maxLines = 1) },
        shape = RoundedCornerShape(16.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = fd.surface, labelColor = fd.muted,
            selectedContainerColor = fd.accent.copy(alpha = 0.18f), selectedLabelColor = fd.accent
        ),
        border = FilterChipDefaults.filterChipBorder(true, selected, borderColor = fd.border, selectedBorderColor = fd.accent.copy(alpha = 0.5f))
    )
}

@Composable
private fun ExpiringTab(data: AppData, nav: NavController) {
    val fd = LocalFd.current
    var range by rememberSaveable { mutableIntStateOf(0) }
    val docs = data.docs.filter { !it.archived && it.expiry != null }.filter { d ->
        val s = statusOf(d.expiry)
        when (range) {
            1 -> s == Status.URGENT || s == Status.EXPIRED
            2 -> s == Status.SOON || s == Status.URGENT || s == Status.EXPIRED
            3 -> s == Status.EXPIRED
            else -> true
        }
    }.sortedBy { it.expiry }
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 136.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Text(stringResource(R.string.tab_expiring), color = fd.ink, style = TypeScale.xxl, fontWeight = FontWeight.ExtraBold) }
        item { Text(stringResource(R.string.expiring_sub), color = fd.muted, style = TypeScale.sm) }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FdFilterChip(range == 0, stringResource(R.string.filter_all)) { range = 0 } }
                item { FdFilterChip(range == 1, stringResource(R.string.filter_30)) { range = 1 } }
                item { FdFilterChip(range == 2, stringResource(R.string.filter_90)) { range = 2 } }
                item { FdFilterChip(range == 3, stringResource(R.string.filter_expired)) { range = 3 } }
            }
        }
        if (docs.isEmpty()) item { Text(stringResource(R.string.nothing_expiring), color = fd.muted) }
        val groups = listOf(
            Triple(R.string.group_expired, fd.red, docs.filter { statusOf(it.expiry) == Status.EXPIRED }),
            Triple(R.string.group_30, fd.red, docs.filter { statusOf(it.expiry) == Status.URGENT }),
            Triple(R.string.group_90, fd.amber, docs.filter { statusOf(it.expiry) == Status.SOON }),
            Triple(R.string.group_later, fd.green, docs.filter { statusOf(it.expiry) == Status.VALID })
        )
        groups.forEach { (title, color, list) ->
            if (list.isNotEmpty()) {
                item(key = "h$title") {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                        com.aminx.familydocs.ui.Dot(color, 8.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(title), color = fd.ink, fontWeight = FontWeight.ExtraBold, style = TypeScale.md, modifier = Modifier.weight(1f))
                        Text("${list.size}", color = fd.muted, fontWeight = FontWeight.Bold)
                    }
                }
                items(list, key = { it.id }) { d -> DocRow(data, d, showPerson = true) { nav.navigate(Routes.doc(d.id)) } }
            }
        }
    }
}

@Composable
private fun ShareTab(vm: AppViewModel, data: AppData) {
    val fd = LocalFd.current
    val selected = remember { mutableStateMapOf<String, Boolean>() }
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    var format by rememberSaveable { mutableStateOf(ShareFormat.ZIP) }
    val allDocs = data.persons.flatMap { data.activeDocs(it.id) }
    val count = allDocs.count { selected[it.id] == true }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 136.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Text(stringResource(R.string.tab_share), color = fd.ink, style = TypeScale.xxl, fontWeight = FontWeight.ExtraBold) }
        item { Text(stringResource(R.string.share_sub), color = fd.muted, style = TypeScale.sm) }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle(stringResource(R.string.selected_count, count), Modifier.weight(1f))
                TextButton(onClick = {
                    val all = count < allDocs.size
                    allDocs.forEach { selected[it.id] = all }
                }) { Text(stringResource(if (count < allDocs.size) R.string.select_all else R.string.select_none)) }
            }
        }
        if (data.persons.isEmpty()) item { Text(stringResource(R.string.empty_people_sub), color = fd.muted) }
        items(data.persons, key = { it.id }) { p ->
            val docs = data.activeDocs(p.id)
            val n = docs.count { selected[it.id] == true }
            val state = when {
                docs.isEmpty() || n == 0 -> ToggleableState.Off
                n == docs.size -> ToggleableState.On
                else -> ToggleableState.Indeterminate
            }
            FdCard {
                Column(Modifier.padding(vertical = 8.dp)) {
                    Row(
                        Modifier.fillMaxWidth().clickable { expanded[p.id] = !(expanded[p.id] ?: false) }.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TriStateCheckbox(state = state, onClick = {
                            val v = state != ToggleableState.On
                            docs.forEach { selected[it.id] = v }
                        }, enabled = docs.isNotEmpty())
                        Avatar(p, 40.dp)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(p.fullName, color = fd.ink, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(stringResource(R.string.selected_of, n, docs.size), color = fd.muted, style = TypeScale.xs)
                        }
                        Icon(if (expanded[p.id] == true) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, tint = fd.muted)
                        Spacer(Modifier.width(8.dp))
                    }
                    if (expanded[p.id] == true) docs.forEach { d ->
                        Row(
                            Modifier.fillMaxWidth().clickable { selected[d.id] = !(selected[d.id] ?: false) }.padding(start = 48.dp, end = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = selected[d.id] == true, onCheckedChange = { selected[d.id] = it })
                            Text(
                                typeName(data, d.type) + if (d.number.isNotBlank()) " · ${d.number}" else "",
                                color = fd.ink, style = TypeScale.sm, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        item { SectionTitle(stringResource(R.string.format)) }
        item {
            FdCard {
                Column(Modifier.padding(vertical = 8.dp)) {
                    FormatRow(format == ShareFormat.ZIP, stringResource(R.string.format_zip), stringResource(R.string.format_zip_sub)) { format = ShareFormat.ZIP }
                    FormatRow(format == ShareFormat.MERGED_PER_PERSON, stringResource(R.string.format_merged), stringResource(R.string.format_merged_sub)) { format = ShareFormat.MERGED_PER_PERSON }
                    FormatRow(format == ShareFormat.SINGLE_PDF, stringResource(R.string.format_single), stringResource(R.string.format_single_sub)) { format = ShareFormat.SINGLE_PDF }
                }
            }
        }
        item {
            Button(
                onClick = {
                    val sel: Map<String, List<Doc>> = data.persons.associate { p -> p.id to data.activeDocs(p.id).filter { selected[it.id] == true } }
                    if (sel.values.all { it.isEmpty() }) vm.toast(R.string.err_nothing_selected) else vm.shareSelection(sel, format)
                },
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Icon(Icons.Outlined.Share, null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.share_n, count))
            }
        }
        item { Text(stringResource(R.string.share_warning), color = fd.muted, style = TypeScale.xs) }
    }
}

@Composable
private fun FormatRow(selected: Boolean, title: String, sub: String, onClick: () -> Unit) {
    val fd = LocalFd.current
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = onClick)
        Column(Modifier.weight(1f)) {
            Text(title, color = fd.ink, fontWeight = FontWeight.Bold, style = TypeScale.md)
            Text(sub, color = fd.muted, style = TypeScale.xs)
        }
    }
}
