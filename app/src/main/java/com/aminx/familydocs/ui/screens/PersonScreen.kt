package com.aminx.familydocs.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.saveable.rememberSaveable
import com.aminx.familydocs.ui.countryLabel
import com.aminx.familydocs.ui.countryName
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.aminx.familydocs.R
import com.aminx.familydocs.data.AppData
import com.aminx.familydocs.data.DocTypes
import com.aminx.familydocs.ui.SectionTitle
import com.aminx.familydocs.ui.AppViewModel
import com.aminx.familydocs.ui.Avatar
import com.aminx.familydocs.ui.CaptureDialog
import com.aminx.familydocs.ui.DocRow
import com.aminx.familydocs.ui.FdCard
import com.aminx.familydocs.ui.Routes
import com.aminx.familydocs.ui.rememberCapture
import com.aminx.familydocs.ui.theme.LocalFd

@Composable
fun PersonScreen(vm: AppViewModel, data: AppData, nav: NavController, personId: String) {
    val fd = LocalFd.current
    val person = data.person(personId) ?: com.aminx.familydocs.data.Vault.data.value.person(personId)
    LaunchedEffect(person) { if (person == null && nav.currentDestination?.route == "person/{id}") nav.popBackStack() }
    if (person == null) return
    var edit by remember { mutableStateOf(false) }
    var delete by remember { mutableStateOf(false) }
    var capture by remember { mutableStateOf(false) }
    val cap = rememberCapture(vm) { nav.navigate(Routes.form(personId = personId)) }
    val allDocs = data.activeDocs(personId)
    var countryFilter by rememberSaveable { mutableStateOf<String?>(null) }
    val countries = allDocs.map { it.country }.distinct()
        .sortedWith(compareBy({ it.isBlank() }, { it != person.primaryCountry }, { it }))
    val filtered = if (countryFilter == null) allDocs else allDocs.filter { it.country == countryFilter }
    val docs = filtered.filter { it.type != DocTypes.OLD_PASSPORT }
    val oldPassports = filtered.filter { it.type == DocTypes.OLD_PASSPORT }.sortedByDescending { it.createdAt }
    var oldCapture by remember { mutableStateOf(false) }
    val oldCap = rememberCapture(vm) { nav.navigate(Routes.form(personId = personId, type = DocTypes.OLD_PASSPORT)) }

    Scaffold(
        containerColor = fd.bg,
        topBar = {
            TopAppBar(
                title = { Text(person.fullName, maxLines = 1) },
                navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
                actions = {
                    IconButton(onClick = { edit = true }) { Icon(Icons.Outlined.Edit, stringResource(R.string.edit)) }
                    IconButton(onClick = { delete = true }) { Icon(Icons.Outlined.Delete, stringResource(R.string.delete)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = fd.bg)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { capture = true }, containerColor = fd.accent, contentColor = fd.onAccent,
                icon = { Icon(Icons.Outlined.Add, null) }, text = { Text(stringResource(R.string.add_document), fontWeight = FontWeight.Bold) }
            )
        }
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FdCard {
                    Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(person, 64.dp)
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(person.fullName, color = fd.ink, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                            if (person.relation.isNotBlank()) Text(person.relation, color = fd.muted, fontSize = 14.sp)
                            if (person.primaryCountry.isNotBlank()) Text(
                                countryLabel(person.primaryCountry), color = fd.accent, fontWeight = FontWeight.SemiBold, fontSize = 14.sp
                            )
                            Text(stringResource(R.string.doc_count, allDocs.size), color = fd.muted, fontSize = 13.sp)
                        }
                    }
                }
            }
            if (countries.size > 1 || (countries.size == 1 && countries[0].isNotBlank())) item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FdFilterChip(countryFilter == null, stringResource(R.string.filter_all) + " (${allDocs.size})") { countryFilter = null }
                    }
                    items(countries) { c ->
                        val n = allDocs.count { it.country == c }
                        val star = if (c.isNotBlank() && c == person.primaryCountry) " ★" else ""
                        val label = (if (c.isBlank()) stringResource(R.string.no_country) else countryLabel(c)) + " ($n)$star"
                        FdFilterChip(countryFilter == c, label) { countryFilter = if (countryFilter == c) null else c }
                    }
                }
            }
            val cf = countryFilter
            if (cf != null && cf.isNotBlank() && cf != person.primaryCountry) item {
                TextButton(onClick = { vm.setPrimaryCountry(person.id, cf) }) {
                    Text("★ " + stringResource(R.string.set_primary, countryName(cf)), fontWeight = FontWeight.Bold)
                }
            }
            if (docs.isEmpty()) item {
                Text(stringResource(R.string.empty_docs), color = fd.muted, modifier = Modifier.padding(8.dp))
            }
            items(docs, key = { it.id }) { d -> DocRow(data, d, showPerson = false) { nav.navigate(Routes.doc(d.id)) } }
            item {
                SectionTitle(stringResource(R.string.old_passports) + " (${oldPassports.size})", Modifier.padding(top = 8.dp)) {
                    TextButton(onClick = { oldCapture = true }) { Text("+ " + stringResource(R.string.add), fontWeight = FontWeight.Bold) }
                }
            }
            if (oldPassports.isEmpty()) item {
                Text(stringResource(R.string.old_passports_empty), color = fd.muted, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 4.dp))
            }
            items(oldPassports, key = { it.id }) { d -> DocRow(data, d, showPerson = false) { nav.navigate(Routes.doc(d.id)) } }
        }
    }

    if (oldCapture) CaptureDialog(oldCap, onManual = {
        vm.startManual(); nav.navigate(Routes.form(personId = personId, manual = true, type = DocTypes.OLD_PASSPORT))
    }) { oldCapture = false }
    if (capture) CaptureDialog(cap, onManual = { vm.startManual(); nav.navigate(Routes.form(personId = personId, manual = true)) }) { capture = false }
    if (edit) PersonDialog(data, person, onDismiss = { edit = false }) { n, r, c -> edit = false; vm.updatePerson(person.id, n, r, c) }
    if (delete) AlertDialog(
        onDismissRequest = { delete = false },
        title = { Text(stringResource(R.string.delete_person_q)) },
        text = { Text(stringResource(R.string.delete_person_msg, person.fullName, allDocs.size)) },
        confirmButton = {
            TextButton(onClick = { delete = false; vm.deletePerson(person.id) }) {
                Text(stringResource(R.string.delete), color = fd.red)
            }
        },
        dismissButton = { TextButton(onClick = { delete = false }) { Text(stringResource(R.string.cancel)) } }
    )
}
