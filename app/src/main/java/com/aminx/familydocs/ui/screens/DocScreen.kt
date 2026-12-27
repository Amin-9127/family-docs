package com.aminx.familydocs.ui.screens

import android.content.ActivityNotFoundException
import com.aminx.familydocs.ui.theme.TypeScale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Surface
import androidx.compose.ui.text.style.TextOverflow
import com.aminx.familydocs.data.Countries
import com.aminx.familydocs.data.Status
import com.aminx.familydocs.data.statusOf
import com.aminx.familydocs.ui.daysText
import com.aminx.familydocs.ui.theme.statusBg
import com.aminx.familydocs.ui.theme.statusFg
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.aminx.familydocs.R
import com.aminx.familydocs.data.AppData
import com.aminx.familydocs.ui.AppViewModel
import com.aminx.familydocs.ui.FdCard
import com.aminx.familydocs.ui.PageImage
import com.aminx.familydocs.ui.Routes
import com.aminx.familydocs.ui.SectionTitle
import com.aminx.familydocs.ui.StatusChip
import com.aminx.familydocs.ui.calendarIntent
import com.aminx.familydocs.ui.CaptureDialog
import com.aminx.familydocs.ui.countryLabel
import com.aminx.familydocs.ui.formatDate
import com.aminx.familydocs.ui.rememberCapture
import com.aminx.familydocs.ui.theme.LocalFd
import com.aminx.familydocs.ui.typeName

@Composable
fun DocScreen(vm: AppViewModel, data: AppData, nav: NavController, docId: String) {
    val fd = LocalFd.current
    val ctx = LocalContext.current
    val doc = data.doc(docId) ?: com.aminx.familydocs.data.Vault.data.value.doc(docId)
    LaunchedEffect(doc) { if (doc == null && nav.currentDestination?.route == "doc/{id}") nav.popBackStack() }
    if (doc == null) return
    val person = data.person(doc.personId)
    var confirmDelete by remember { mutableStateOf(false) }
    var pageToDelete by remember { mutableStateOf<String?>(null) }
    var addDay by remember { mutableStateOf(false) }
    var addPagesDialog by remember { mutableStateOf(false) }
    var renewDialog by remember { mutableStateOf(false) }
    val addPages = rememberCapture(vm) { vm.appendPendingPages(doc.id) }
    val renew = rememberCapture(vm) { nav.navigate(Routes.form(personId = doc.personId, renewOf = doc.id)) }
    val tName = typeName(data, doc.type)
    val calTitle = stringResource(R.string.calendar_title, tName, person?.fullName ?: "")
    val calDesc = stringResource(R.string.calendar_desc)

    val status = statusOf(doc.expiry)
    val isOld = doc.type == com.aminx.familydocs.data.DocTypes.OLD_PASSPORT
    Scaffold(
        containerColor = fd.bg,
        topBar = {
            TopAppBar(
                title = { Text(person?.fullName ?: tName, maxLines = 1, style = TypeScale.lg) },
                navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = fd.bg)
            )
        }
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Status first: what it is and how long it has left
            item {
                val glow = if (doc.expiry != null && !doc.archived) fd.statusFg(status) else fd.accent
                val phase = com.aminx.familydocs.ui.rememberAmbientPhase()
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                        .background(if (doc.expiry != null && !doc.archived) fd.statusBg(status) else fd.surface)
                        .drawBehind {
                            val c = androidx.compose.ui.geometry.Offset(size.width * (0.85f + 0.06f * kotlin.math.sin(phase.value)), size.height * (0.2f + 0.1f * kotlin.math.cos(phase.value)))
                            val r = size.width * 0.7f
                            drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(listOf(glow.copy(alpha = 0.28f), androidx.compose.ui.graphics.Color.Transparent), center = c, radius = r), radius = r, center = c)
                        }
                        .padding(24.dp)
                ) {
                    Text(
                        (if (doc.country.isNotBlank()) Countries.flag(doc.country) + "  " else "") + tName,
                        color = fd.ink, style = TypeScale.lg, fontWeight = FontWeight.ExtraBold
                    )
                    if (doc.number.isNotBlank()) Text(doc.number, color = fd.muted, style = TypeScale.sm, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(16.dp))
                    when {
                        isOld -> Text(stringResource(R.string.pages_count, doc.pages.size), color = fd.ink, style = TypeScale.xxl, fontWeight = FontWeight.ExtraBold)
                        doc.expiry == null -> Text(stringResource(R.string.no_expiry), color = fd.muted, style = TypeScale.xxl, fontWeight = FontWeight.ExtraBold)
                        else -> {
                            Text(daysText(doc.expiry), color = if (doc.archived) fd.muted else fd.statusFg(status), style = TypeScale.xxl, fontWeight = FontWeight.ExtraBold)
                            Text(
                                stringResource(if (status == Status.EXPIRED) R.string.expired_since else R.string.expires_on, formatDate(doc.expiry)),
                                color = fd.ink, style = TypeScale.sm
                            )
                        }
                    }
                }
            }
            if (doc.archived) item {
                Text(
                    stringResource(R.string.archived_banner), color = fd.amber, fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(fd.amberBg).padding(16.dp)
                )
            }
            // 2. Main actions
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.shareDoc(doc) }, modifier = Modifier.weight(1f).height(56.dp), shape = RoundedCornerShape(16.dp)) {
                        Icon(Icons.Outlined.Share, null, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.share_pdf), fontWeight = FontWeight.Bold)
                    }
                    if (doc.pages.isNotEmpty()) FilledTonalButton(
                        onClick = { nav.navigate(Routes.show(doc.id)) }, modifier = Modifier.weight(1f).height(56.dp), shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = fd.surface2, contentColor = fd.ink)
                    ) {
                        Icon(Icons.Outlined.Fullscreen, null, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.quick_show), fontWeight = FontWeight.Bold)
                    }
                }
            }
            // 3. Pages
            if (doc.pages.isEmpty()) item {
                FdCard {
                    Column(Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.no_pages), color = fd.muted, style = TypeScale.sm)
                    }
                }
            }
            if (doc.pages.isNotEmpty()) item {
                val pager = rememberPagerState { doc.pages.size }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    HorizontalPager(state = pager, pageSpacing = 16.dp, modifier = Modifier.fillMaxWidth().height(240.dp)) { i ->
                        Box(
                            Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).background(fd.surface2)
                                .clickable { nav.navigate(Routes.show(doc.id)) },
                            contentAlignment = Alignment.Center
                        ) {
                            PageImage(doc.pages[i], 1400, Modifier.fillMaxSize().padding(8.dp))
                            if (!doc.archived && doc.pages.size > 1) {
                                IconButton(
                                    onClick = { pageToDelete = doc.pages[i] },
                                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(40.dp)
                                        .clip(RoundedCornerShape(8.dp)).background(fd.bg.copy(alpha = 0.7f))
                                ) { Icon(Icons.Outlined.Delete, stringResource(R.string.delete_page), tint = fd.ink, modifier = Modifier.size(16.dp)) }
                            }
                        }
                    }
                    if (doc.pages.size > 1) {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            repeat(doc.pages.size) { i ->
                                Box(
                                    Modifier.size(if (i == pager.currentPage) 16.dp else 8.dp, 8.dp).clip(RoundedCornerShape(4.dp))
                                        .background(if (i == pager.currentPage) fd.accent else fd.muted.copy(alpha = 0.4f))
                                )
                            }
                        }
                    }
                }
            }
            // 4. Secondary actions as equal tiles
            if (!doc.archived) item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ActionTile(Icons.Outlined.Edit, stringResource(R.string.edit)) { nav.navigate(Routes.form(docId = doc.id)) }
                    ActionTile(Icons.Outlined.AddAPhoto, stringResource(R.string.add_pages)) { addPagesDialog = true }
                    if (!isOld) ActionTile(Icons.Outlined.Autorenew, stringResource(R.string.renew)) { renewDialog = true }
                    if (doc.expiry != null) ActionTile(Icons.Outlined.CalendarMonth, stringResource(R.string.calendar_short)) {
                        try {
                            vm.externalActivity = true
                            ctx.startActivity(calendarIntent(calTitle, calDesc, doc.expiry))
                        } catch (e: ActivityNotFoundException) {
                            vm.externalActivity = false
                            vm.toast(R.string.err_no_calendar)
                        }
                    }
                }
            }
            // 5. Details
            item {
                FdCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        InfoRow(stringResource(R.string.person), person?.fullName ?: "—")
                        InfoRow(stringResource(R.string.doc_type), tName)
                        InfoRow(stringResource(R.string.country), if (doc.country.isBlank()) "—" else countryLabel(doc.country))
                        InfoRow(stringResource(R.string.doc_number), doc.number.ifBlank { "—" })
                        if (!isOld) InfoRow(stringResource(R.string.expiry_date), formatDate(doc.expiry))
                        InfoRow(stringResource(R.string.pages), "${doc.pages.size}")
                    }
                }
            }
            if (!doc.archived && doc.expiry != null) item {
                FdCard {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.reminders), color = fd.ink, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.reminders_tap_remove), color = fd.muted, style = TypeScale.xs)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            doc.reminderDays.forEach { d ->
                                InputChip(
                                    selected = true, onClick = { vm.setReminders(doc.id, doc.reminderDays - d) },
                                    label = { Text(stringResource(R.string.n_days_before, d)) },
                                    trailingIcon = { Text("×", fontWeight = FontWeight.Bold) },
                                    colors = InputChipDefaults.inputChipColors(selectedContainerColor = fd.accent.copy(alpha = 0.18f), selectedLabelColor = fd.accent)
                                )
                            }
                            InputChip(selected = false, onClick = { addDay = true }, label = { Text("+ " + stringResource(R.string.add)) })
                        }
                    }
                }
            }
            val history = data.history(doc)
            if (history.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.history)) }
                history.forEach { h ->
                    item(key = h.id) {
                        FdCard(onClick = { nav.navigate(Routes.doc(h.id)) }) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.History, null, tint = fd.muted)
                                Spacer(Modifier.width(16.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(h.number.ifBlank { tName }, color = fd.ink, fontWeight = FontWeight.Bold)
                                    Text(stringResource(R.string.expired_on, formatDate(h.expiry)), color = fd.muted, style = TypeScale.xs)
                                }
                            }
                        }
                    }
                }
            }
            // 6. Destructive action last, out of the way
            item {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.Delete, null, tint = fd.red, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.delete_document), color = fd.red, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (vm.busy) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { androidx.compose.material3.CircularProgressIndicator() }

    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text(stringResource(R.string.delete_doc_q)) },
        text = { Text(stringResource(R.string.delete_doc_msg)) },
        confirmButton = { TextButton(onClick = { confirmDelete = false; vm.deleteDoc(doc.id) }) { Text(stringResource(R.string.delete), color = fd.red) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } }
    )
    pageToDelete?.let { pid ->
        AlertDialog(
            onDismissRequest = { pageToDelete = null },
            title = { Text(stringResource(R.string.delete_page)) },
            confirmButton = { TextButton(onClick = { pageToDelete = null; vm.deletePage(doc.id, pid) }) { Text(stringResource(R.string.delete), color = fd.red) } },
            dismissButton = { TextButton(onClick = { pageToDelete = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }
    if (addPagesDialog) CaptureDialog(addPages) { addPagesDialog = false }
    if (renewDialog) CaptureDialog(renew, onManual = {
        vm.startManual(); nav.navigate(Routes.form(personId = doc.personId, renewOf = doc.id, manual = true))
    }) { renewDialog = false }
    if (addDay) DaysDialog(doc.reminderDays, onDismiss = { addDay = false }) { addDay = false; vm.setReminders(doc.id, it) }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val fd = LocalFd.current
    Row {
        Text(label, color = fd.muted, style = TypeScale.sm, modifier = Modifier.width(120.dp))
        Text(value, color = fd.ink, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun RowScope.ActionTile(icon: ImageVector, label: String, onClick: () -> Unit) {
    val fd = LocalFd.current
    Surface(
        onClick = onClick, shape = RoundedCornerShape(16.dp), color = fd.surface,
        border = BorderStroke(1.dp, fd.border), modifier = Modifier.weight(1f).height(80.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.padding(8.dp)) {
            Icon(icon, null, tint = fd.accent, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(8.dp))
            Text(label, color = fd.ink, style = TypeScale.xs, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
