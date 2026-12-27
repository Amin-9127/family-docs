package com.aminx.familydocs.ui.screens

import android.Manifest
import com.aminx.familydocs.ui.theme.TypeScale
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.aminx.familydocs.BuildConfig
import com.aminx.familydocs.R
import com.aminx.familydocs.data.AppData
import com.aminx.familydocs.reminders.ReminderWorker
import com.aminx.familydocs.ui.AppViewModel
import com.aminx.familydocs.ui.FdCard
import com.aminx.familydocs.ui.Routes
import com.aminx.familydocs.ui.theme.LocalFd
import java.time.LocalDate

@Composable
fun SettingsTab(vm: AppViewModel, data: AppData, nav: NavController) {
    val fd = LocalFd.current
    val ctx = LocalContext.current
    val prefs = vm.prefs
    var dialog by remember { mutableStateOf<String?>(null) }
    var backupUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var restoreUri by remember { mutableStateOf<android.net.Uri?>(null) }

    val createLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) { backupUri = uri; dialog = "backup_pass" }
    }
    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { restoreUri = uri; dialog = "restore_pass" }
    }
    var notifGranted by remember {
        mutableStateOf(Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notifGranted = it }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 136.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { Text(stringResource(R.string.tab_settings), color = fd.ink, style = TypeScale.xxl, fontWeight = FontWeight.ExtraBold) }

        item { Group(stringResource(R.string.security)) }
        item {
            FdCard {
                Column {
                    val names = prefs.enabledMethods().map { methodName(it) }.joinToString(" + ")
                    NavRow(Icons.Outlined.Lock, stringResource(R.string.lock_methods),
                        names + if (prefs.requiredCount() > 1) " · " + stringResource(R.string.two_required) else "") { nav.navigate(Routes.SECURITY) }
                    NavRow(Icons.Outlined.Timer, stringResource(R.string.auto_lock), autoLockLabel(prefs.autoLockMinutes)) { dialog = "autolock" }
                    Row(Modifier.padding(16.dp)) {
                        ToggleRow(Icons.Outlined.VisibilityOff, stringResource(R.string.hide_recents), stringResource(R.string.hide_recents_sub), prefs.hideRecents) { prefs.hideRecents = it }
                    }
                }
            }
        }

        item { Group(stringResource(R.string.appearance)) }
        item {
            FdCard {
                Column {
                    Row(Modifier.padding(16.dp)) {
                        ToggleRow(Icons.Outlined.DarkMode, stringResource(R.string.dark_mode), null, prefs.darkMode) { prefs.darkMode = it }
                    }
                    NavRow(Icons.Outlined.Language, stringResource(R.string.language),
                        if (currentLanguage() == "ar") "العربية" else "English") { dialog = "lang" }
                }
            }
        }

        item { Group(stringResource(R.string.reminders)) }
        item {
            FdCard {
                Column {
                    NavRow(Icons.Outlined.Alarm, stringResource(R.string.default_reminders),
                        prefs.defaultReminders.joinToString(", ") + " " + stringResource(R.string.days_before)) { dialog = "reminders" }
                    NavRow(Icons.Outlined.Schedule, stringResource(R.string.reminder_time), "%02d:00".format(prefs.reminderHour)) { dialog = "hour" }
                    if (!notifGranted) NavRow(Icons.Outlined.NotificationsActive, stringResource(R.string.allow_notifications), stringResource(R.string.allow_notifications_sub)) {
                        if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }
        }

        item { Group(stringResource(R.string.documents)) }
        item {
            FdCard {
                NavRow(Icons.Outlined.Category, stringResource(R.string.doc_types), stringResource(R.string.doc_types_sub)) { nav.navigate(Routes.TYPES) }
            }
        }

        item { Group(stringResource(R.string.backup)) }
        item {
            FdCard {
                Column {
                    NavRow(Icons.Outlined.Backup, stringResource(R.string.create_backup), stringResource(R.string.create_backup_sub)) {
                        vm.externalActivity = true
                        createLauncher.launch("FamilyDocs-backup-${LocalDate.now()}.fdbak")
                    }
                    NavRow(Icons.Outlined.Restore, stringResource(R.string.restore_backup), stringResource(R.string.restore_backup_sub)) {
                        vm.externalActivity = true
                        openLauncher.launch(arrayOf("*/*"))
                    }
                }
            }
        }
        item {
            FdCard {
                NavRow(Icons.Outlined.Info, stringResource(R.string.app_name), stringResource(R.string.version, BuildConfig.VERSION_NAME) +
                    " · " + stringResource(R.string.stats_line, data.persons.size, data.docs.count { !it.archived })) {}
            }
        }
    }

    when (dialog) {
        "autolock" -> ChoiceDialog(
            stringResource(R.string.auto_lock), listOf(0, 1, 5, 15), prefs.autoLockMinutes, { autoLockLabel(it) },
            onDismiss = { dialog = null }
        ) { prefs.autoLockMinutes = it; dialog = null }
        "lang" -> ChoiceDialog(
            stringResource(R.string.language), listOf("en", "ar"), currentLanguage(), { if (it == "ar") "العربية" else "English" },
            onDismiss = { dialog = null }
        ) { dialog = null; setLanguage(it) }
        "hour" -> ChoiceDialog(
            stringResource(R.string.reminder_time), (6..22).toList(), prefs.reminderHour, { "%02d:00".format(it) },
            onDismiss = { dialog = null }
        ) { prefs.reminderHour = it; ReminderWorker.schedule(ctx, it, replace = true); dialog = null }
        "reminders" -> DaysDialog(prefs.defaultReminders, onDismiss = { dialog = null }) { prefs.defaultReminders = it; dialog = null }
        "backup_pass" -> PasswordDialog(stringResource(R.string.create_backup), stringResource(R.string.backup_pass_hint), confirm = true,
            onDismiss = { dialog = null }) { pass -> dialog = null; backupUri?.let { vm.createBackup(it, pass) } }
        "restore_pass" -> PasswordDialog(stringResource(R.string.restore_backup), stringResource(R.string.restore_warning), confirm = false,
            onDismiss = { dialog = null }) { pass -> dialog = null; restoreUri?.let { vm.restoreBackup(it, pass) } }
    }
}

@Composable
fun autoLockLabel(min: Int): String =
    if (min == 0) stringResource(R.string.immediately) else stringResource(R.string.after_minutes, min)

@Composable
private fun Group(title: String) {
    val fd = LocalFd.current
    Text(title, color = fd.accent, fontWeight = FontWeight.Bold, style = TypeScale.sm, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
}

@Composable
fun NavRow(icon: ImageVector, title: String, sub: String?, onClick: () -> Unit) {
    val fd = LocalFd.current
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = fd.accent, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = fd.ink, fontWeight = FontWeight.Bold, style = TypeScale.md)
            if (!sub.isNullOrBlank()) Text(sub, color = fd.muted, style = TypeScale.xs)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = fd.muted)
    }
}

@Composable
fun <T> ChoiceDialog(title: String, options: List<T>, current: T, label: @Composable (T) -> String, onDismiss: () -> Unit, onPick: (T) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { o ->
                    Row(Modifier.fillMaxWidth().clickable { onPick(o) }.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = o == current, onClick = { onPick(o) })
                        Text(label(o))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
fun DaysDialog(initial: List<Int>, onDismiss: () -> Unit, onSave: (List<Int>) -> Unit) {
    val fd = LocalFd.current
    var days by remember { mutableStateOf(initial.distinct().sortedDescending()) }
    var input by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reminder_days)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.reminder_days_sub), style = TypeScale.sm, color = fd.muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    days.forEach { d ->
                        InputChip(
                            selected = true, onClick = { days = days - d },
                            label = { Text(stringResource(R.string.n_days, d)) },
                            trailingIcon = { Text("×", fontWeight = FontWeight.Bold) },
                            colors = InputChipDefaults.inputChipColors(selectedContainerColor = fd.accent.copy(alpha = 0.18f), selectedLabelColor = fd.accent)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        input, { s -> if (s.length <= 4 && s.all { it.isDigit() }) input = s },
                        label = { Text(stringResource(R.string.days_before)) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        input.toIntOrNull()?.takeIf { it in 0..3650 }?.let { days = (days + it).distinct().sortedDescending() }
                        input = ""
                    }) { Text(stringResource(R.string.add)) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(days) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
fun PasswordDialog(title: String, message: String, confirm: Boolean, onDismiss: () -> Unit, onOk: (String) -> Unit) {
    val fd = LocalFd.current
    var p1 by remember { mutableStateOf("") }
    var p2 by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<Int?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(message, style = TypeScale.sm, color = fd.muted)
                OutlinedTextField(p1, { p1 = it; err = null }, label = { Text(stringResource(R.string.backup_password)) }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                if (confirm) OutlinedTextField(p2, { p2 = it; err = null }, label = { Text(stringResource(R.string.confirm_password)) }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                err?.let { Text(stringResource(it), color = fd.red, style = TypeScale.sm) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    confirm && p1.length < 6 -> err = R.string.err_pass_length
                    confirm && p1 != p2 -> err = R.string.err_pass_match
                    p1.isEmpty() -> err = R.string.err_pass_length
                    else -> onOk(p1)
                }
            }) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}
