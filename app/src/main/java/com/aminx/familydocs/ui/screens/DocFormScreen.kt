package com.aminx.familydocs.ui.screens

import androidx.compose.foundation.background
import com.aminx.familydocs.ui.theme.TypeScale
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.aminx.familydocs.R
import com.aminx.familydocs.data.AppData
import com.aminx.familydocs.data.DocTypes
import com.aminx.familydocs.scan.Ocr
import com.aminx.familydocs.ui.AppViewModel
import com.aminx.familydocs.ui.BytesImage
import com.aminx.familydocs.ui.FdCard
import com.aminx.familydocs.ui.Routes
import com.aminx.familydocs.ui.formatDate
import com.aminx.familydocs.ui.rememberCapture
import com.aminx.familydocs.ui.CaptureDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Surface
import com.aminx.familydocs.ui.CountryField
import com.aminx.familydocs.ui.countryLabel
import com.aminx.familydocs.ui.theme.LocalFd
import java.time.LocalDate

@Composable
fun DocFormScreen(vm: AppViewModel, data: AppData, nav: NavController, docId: String?, presetPerson: String?, renewOf: String?, manual: Boolean = false, presetType: String? = null) {
    val fd = LocalFd.current
    val ctx = LocalContext.current
    val existing = data.doc(docId)
    val renewing = data.doc(renewOf)
    val isNew = existing == null
    val pages = vm.pendingPages

    var personId by remember { mutableStateOf(existing?.personId ?: renewing?.personId ?: presetPerson ?: data.persons.firstOrNull()?.id) }
    var type by remember { mutableStateOf(existing?.type ?: renewing?.type ?: presetType ?: "passport") }
    val isOldPassport = type == DocTypes.OLD_PASSPORT
    var addMore by remember { mutableStateOf(false) }
    val more = rememberCapture(vm, append = true) { }
    var number by remember { mutableStateOf(existing?.number ?: renewing?.number ?: "") }
    var expiry by remember { mutableStateOf(existing?.expiry) }
    var country by remember {
        mutableStateOf(existing?.country ?: renewing?.country ?: data.person(personId)?.primaryCountry ?: "")
    }
    var hasExpiry by remember { mutableStateOf(existing?.let { it.expiry != null } ?: true) }
    var reminders by remember { mutableStateOf(renewing?.reminderDays ?: vm.prefs.defaultReminders) }
    var suggestion by remember { mutableStateOf<Ocr.Suggestion?>(null) }
    var reading by remember { mutableStateOf(isNew && pages.isNotEmpty()) }
    var showPicker by remember { mutableStateOf(false) }
    var showDays by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) {
        if (isNew && pages.isEmpty() && !manual) nav.popBackStack()
    }
    val firstPage = pages.firstOrNull()
    LaunchedEffect(firstPage) {
        if (!isNew) return@LaunchedEffect
        if (firstPage == null) { reading = false; suggestion = null; return@LaunchedEffect }
        reading = true
        suggestion = vm.ocr(listOf(firstPage))
        reading = false
    }

    Scaffold(
        containerColor = fd.bg,
        bottomBar = {
            Surface(color = fd.bg) {
                Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 24.dp, vertical = 8.dp)) {
                    Button(
                        onClick = {
                            val pid = personId
                            when {
                                pid == null -> error = R.string.err_pick_person
                                !isOldPassport && hasExpiry && expiry == null -> error = R.string.err_pick_expiry
                                isNew -> vm.saveNewDoc(pid, type, number, if (hasExpiry && !isOldPassport) expiry else null, reminders, renewOf, country) { id ->
                                    nav.navigate(Routes.doc(id)) { popUpTo(Routes.MAIN) }
                                }
                                else -> {
                                    vm.updateDoc(existing!!.id, pid, type, number, if (hasExpiry && !isOldPassport) expiry else null, country)
                                    nav.popBackStack()
                                }
                            }
                        },
                        enabled = !vm.busy,
                        modifier = Modifier.fillMaxWidth().height(56.dp)
                    ) { Text(stringResource(R.string.save), fontWeight = FontWeight.Bold) }
                }
            }
        },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (!isNew) R.string.edit_details else if (renewing != null) R.string.renew else R.string.new_document)) },
                navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = fd.bg)
            )
        }
    ) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isNew && pages.isEmpty()) {
                Text(stringResource(R.string.manual_hint), color = fd.muted, style = TypeScale.sm)
            }
            if (isNew) {
                FormLabel(stringResource(R.string.section_pages))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(pages) { i, bytes ->
                        Box(Modifier.size(112.dp, 144.dp).clip(RoundedCornerShape(16.dp)).background(fd.surface2)
                            .clickable(enabled = i > 0) { vm.movePendingFirst(i) }) {
                            BytesImage(bytes, 500, Modifier.fillMaxSize(), ContentScale.Crop)
                            IconButton(
                                onClick = { vm.removePending(i) },
                                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(32.dp)
                                    .clip(RoundedCornerShape(8.dp)).background(fd.bg.copy(alpha = 0.75f))
                            ) { Icon(Icons.Outlined.Close, stringResource(R.string.delete_page), tint = fd.ink, modifier = Modifier.size(16.dp)) }
                            Text(
                                if (i == 0) stringResource(R.string.page_first) else "${i + 1}",
                                color = if (i == 0) fd.onAccent else fd.ink, style = TypeScale.xs, fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp).clip(RoundedCornerShape(8.dp))
                                    .background(if (i == 0) fd.accent else fd.bg.copy(alpha = 0.75f)).padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    item {
                        Surface(
                            onClick = { addMore = true }, shape = RoundedCornerShape(16.dp), color = fd.surface,
                            border = BorderStroke(1.dp, fd.accent.copy(alpha = 0.5f)), modifier = Modifier.size(112.dp, 144.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Icon(Icons.Outlined.AddAPhoto, null, tint = fd.accent)
                                Spacer(Modifier.height(8.dp))
                                Text(stringResource(R.string.add_page), color = fd.accent, style = TypeScale.xs, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                if (pages.isNotEmpty()) Text(stringResource(R.string.pages_hint, pages.size), color = fd.muted, style = TypeScale.xs)
            }
            if (isNew && pages.isNotEmpty() && !isOldPassport) {

                FdCard {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.AutoAwesome, null, tint = fd.accent)
                        Spacer(Modifier.width(16.dp))
                        val s = suggestion
                        when {
                            reading -> {
                                Text(stringResource(R.string.auto_reading), color = fd.muted, modifier = Modifier.weight(1f))
                                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                            }
                            s == null || (s.expiry == null && s.number == null) ->
                                Text(stringResource(R.string.auto_none), color = fd.muted, style = TypeScale.sm, modifier = Modifier.weight(1f))
                            else -> {
                                Column(Modifier.weight(1f)) {
                                    Text(stringResource(R.string.auto_found), color = fd.ink, fontWeight = FontWeight.Bold)
                                    s.expiry?.let { Text(stringResource(R.string.expiry_date) + ": " + formatDate(it), color = fd.muted, style = TypeScale.sm) }
                                    s.number?.let { Text(stringResource(R.string.doc_number) + ": " + it, color = fd.muted, style = TypeScale.sm) }
                                    s.country?.let { Text(stringResource(R.string.country) + ": " + countryLabel(it), color = fd.muted, style = TypeScale.sm) }
                                }
                                TextButton(onClick = {
                                    s.expiry?.let { expiry = it; hasExpiry = true }
                                    s.number?.let { number = it }
                                    s.country?.let { country = it }
                                    suggestion = null
                                }) { Text(stringResource(R.string.confirm), fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
            }

            // Person
            FormLabel(stringResource(R.string.section_details))
            var personOpen by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = personOpen, onExpandedChange = { personOpen = it }) {
                OutlinedTextField(
                    value = data.person(personId)?.fullName ?: "", onValueChange = {}, readOnly = true,
                    label = { Text(stringResource(R.string.person)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(personOpen) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(expanded = personOpen, onDismissRequest = { personOpen = false }) {
                    data.persons.forEach { p ->
                        DropdownMenuItem(text = { Text(p.fullName) }, onClick = {
                            personId = p.id; personOpen = false
                            if (country.isBlank()) country = p.primaryCountry
                        })
                    }
                }
            }

            // Type
            var typeOpen by remember { mutableStateOf(false) }
            val types = DocTypes.available(ctx, data, type)
            ExposedDropdownMenuBox(expanded = typeOpen, onExpandedChange = { typeOpen = it }) {
                OutlinedTextField(
                    value = DocTypes.name(ctx, data, type), onValueChange = {}, readOnly = true,
                    label = { Text(stringResource(R.string.doc_type)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(typeOpen) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(expanded = typeOpen, onDismissRequest = { typeOpen = false }) {
                    types.forEach { (key, name) ->
                        DropdownMenuItem(text = { Text(name) }, onClick = { type = key; typeOpen = false })
                    }
                    DropdownMenuItem(
                        text = { Text("+ " + stringResource(R.string.manage_types), color = fd.accent) },
                        onClick = { typeOpen = false; nav.navigate(Routes.TYPES) }
                    )
                }
            }

            CountryField(data, country, stringResource(R.string.country)) { country = it }

            OutlinedTextField(
                number, { number = it }, label = { Text(stringResource(R.string.doc_number)) }, singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth()
            )

            if (!isOldPassport) FormLabel(stringResource(R.string.section_expiry))
            if (isOldPassport) Text(stringResource(R.string.old_passport_hint), color = fd.muted, style = TypeScale.sm)
            if (!isOldPassport) FdCard {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.has_expiry), color = fd.ink, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Switch(checked = hasExpiry, onCheckedChange = { hasExpiry = it })
                    }
                    if (hasExpiry) {
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { showPicker = true }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Outlined.CalendarMonth, null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (expiry == null) stringResource(R.string.pick_expiry) else formatDate(expiry))
                        }
                        if (isNew) {
                            Spacer(Modifier.height(16.dp))
                            Text(stringResource(R.string.reminders), color = fd.ink, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                reminders.forEach { d ->
                                    InputChip(
                                        selected = true, onClick = { reminders = reminders - d },
                                        label = { Text(stringResource(R.string.n_days_before, d)) },
                                        trailingIcon = { Text("×", fontWeight = FontWeight.Bold) },
                                        colors = InputChipDefaults.inputChipColors(selectedContainerColor = fd.accent.copy(alpha = 0.18f), selectedLabelColor = fd.accent)
                                    )
                                }
                                InputChip(selected = false, onClick = { showDays = true }, label = { Text("+ " + stringResource(R.string.add)) })
                            }
                        }
                    }
                }
            }

            error?.let { Text(stringResource(it), color = fd.red) }

            Spacer(Modifier.height(16.dp))
        }
        if (vm.busy) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
    }

    if (showPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = (expiry ?: LocalDate.now().plusYears(1)).toEpochDay() * 86_400_000L,
            yearRange = 1950..2100
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { expiry = LocalDate.ofEpochDay(it / 86_400_000L) }
                    showPicker = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text(stringResource(R.string.cancel)) } }
        ) { DatePicker(state = state) }
    }
    if (addMore) CaptureDialog(more) { addMore = false }
    if (showDays) DaysDialog(reminders, onDismiss = { showDays = false }) { reminders = it; showDays = false }
}


@Composable
private fun FormLabel(text: String) {
    val fd = LocalFd.current
    Text(text, color = fd.accent, fontWeight = FontWeight.ExtraBold, style = TypeScale.sm, modifier = Modifier.padding(top = 8.dp))
}
