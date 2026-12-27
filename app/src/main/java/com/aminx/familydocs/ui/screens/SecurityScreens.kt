package com.aminx.familydocs.ui.screens

import android.Manifest
import com.aminx.familydocs.ui.theme.TypeScale
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.fragment.app.FragmentActivity
import com.aminx.familydocs.R
import com.aminx.familydocs.data.LockMethod
import com.aminx.familydocs.data.Prefs
import com.aminx.familydocs.ui.AppViewModel
import com.aminx.familydocs.ui.FdCard
import com.aminx.familydocs.ui.findActivity
import com.aminx.familydocs.ui.theme.LocalFd
import kotlinx.coroutines.delay

fun biometricAvailable(ctx: android.content.Context): Boolean =
    BiometricManager.from(ctx).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
        BiometricManager.BIOMETRIC_SUCCESS

fun showBiometric(activity: FragmentActivity, title: String, cancel: String, onOk: () -> Unit, onFail: () -> Unit = {}) {
    val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onOk()
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = onFail()
        })
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setNegativeButtonText(cancel)
        .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
        .build()
    prompt.authenticate(info)
}

fun setLanguage(tag: String) {
    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
}

fun currentLanguage(): String =
    AppCompatDelegate.getApplicationLocales().get(0)?.language ?: java.util.Locale.getDefault().language

// ------------------------------------------------------------------ Lock screen

@Composable
fun LockScreen(vm: AppViewModel) {
    val fd = LocalFd.current
    val ctx = LocalContext.current
    val prefs = vm.prefs
    val methods = prefs.enabledMethods()
    val required = prefs.requiredCount()
    var passed by remember { mutableStateOf(setOf<LockMethod>()) }
    val remaining = methods.filter { it !in passed }
    var current by remember { mutableStateOf(remaining.firstOrNull { it != LockMethod.FINGERPRINT } ?: remaining.firstOrNull()) }
    var error by remember { mutableStateOf(false) }
    var failures by remember { mutableIntStateOf(0) }
    var lockedUntil by remember { mutableLongStateOf(0L) }
    val bioTitle = stringResource(R.string.unlock_title)
    val cancel = stringResource(R.string.cancel)

    fun pass(m: LockMethod) {
        val now = passed + m
        passed = now
        error = false
        if (now.size >= required) vm.unlock()
        else current = methods.firstOrNull { it !in now && it != LockMethod.FINGERPRINT } ?: methods.firstOrNull { it !in now }
    }

    fun fail() {
        error = true
        failures++
        if (failures >= 5) { lockedUntil = System.currentTimeMillis() + 30_000; failures = 0 }
    }

    fun askBio() {
        showBiometric(ctx.findActivity(), bioTitle, cancel, onOk = { pass(LockMethod.FINGERPRINT) })
    }

    LaunchedEffect(Unit) {
        if (LockMethod.FINGERPRINT in methods && biometricAvailable(ctx)) askBio()
    }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(lockedUntil) {
        while (System.currentTimeMillis() < lockedUntil) { now = System.currentTimeMillis(); delay(500) }
        now = System.currentTimeMillis()
    }
    val coolingDown = now < lockedUntil

    Column(
        Modifier.fillMaxSize().background(fd.bg).statusBarsPadding().navigationBarsPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(40.dp))
        Box(
            Modifier.size(72.dp).clip(RoundedCornerShape(24.dp)).background(fd.accent.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Outlined.Lock, null, tint = fd.accent, modifier = Modifier.size(32.dp)) }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.app_name), color = fd.ink, style = TypeScale.xl, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(8.dp))
        Text(
            if (required > 1) stringResource(R.string.unlock_step, passed.size + 1, required) else stringResource(R.string.unlock_sub),
            color = fd.muted, style = TypeScale.sm, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))

        if (remaining.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                remaining.forEach { m ->
                    val sel = m == current
                    OutlinedButton(
                        onClick = { current = m; if (m == LockMethod.FINGERPRINT) askBio() },
                        colors = if (sel) ButtonDefaults.outlinedButtonColors(containerColor = fd.accent.copy(alpha = 0.15f), contentColor = fd.accent)
                        else ButtonDefaults.outlinedButtonColors(contentColor = fd.muted)
                    ) {
                        Icon(methodIcon(m), null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(methodName(m))
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        if (coolingDown) {
            Text(stringResource(R.string.too_many_attempts), color = fd.red, textAlign = TextAlign.Center)
            return@Column
        }

        when (current) {
            LockMethod.PIN -> PinPad(error = error, onChange = { error = false }) { pin ->
                if (prefs.checkPin(pin)) pass(LockMethod.PIN) else fail()
            }
            LockMethod.PASSWORD -> {
                var text by remember { mutableStateOf("") }
                OutlinedTextField(
                    value = text, onValueChange = { text = it; error = false },
                    label = { Text(stringResource(R.string.password)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    isError = error, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                if (error) Text(stringResource(R.string.wrong_password), color = fd.red, style = TypeScale.sm)
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { if (prefs.checkPassword(text)) pass(LockMethod.PASSWORD) else { fail(); text = "" } },
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) { Text(stringResource(R.string.unlock)) }
            }
            LockMethod.FINGERPRINT -> {
                Button(onClick = { askBio() }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                    Icon(Icons.Outlined.Fingerprint, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.use_fingerprint))
                }
            }
            null -> Button(onClick = { vm.unlock() }) { Text(stringResource(R.string.unlock)) }
        }
    }
}

@Composable
fun methodName(m: LockMethod): String = when (m) {
    LockMethod.FINGERPRINT -> stringResource(R.string.fingerprint)
    LockMethod.PIN -> stringResource(R.string.pin)
    LockMethod.PASSWORD -> stringResource(R.string.password)
}

fun methodIcon(m: LockMethod) = when (m) {
    LockMethod.FINGERPRINT -> Icons.Outlined.Fingerprint
    LockMethod.PIN -> Icons.Outlined.Dialpad
    LockMethod.PASSWORD -> Icons.Outlined.Key
}

@Composable
fun PinPad(error: Boolean, onChange: () -> Unit, onSubmit: (String) -> Unit) {
    val fd = LocalFd.current
    var pin by remember { mutableStateOf("") }
    LaunchedEffect(error) { if (error) pin = "" }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.height(24.dp)) {
            repeat(maxOf(4, pin.length)) { i ->
                Box(
                    Modifier.size(16.dp).clip(CircleShape)
                        .background(if (i < pin.length) fd.accent else fd.surface2)
                )
            }
        }
        if (error) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.wrong_pin), color = fd.red, style = TypeScale.sm)
        }
        Spacer(Modifier.height(24.dp))
        val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "del", "0", "ok")
        keys.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                row.forEach { k ->
                    val bg = if (k == "ok") fd.accent else fd.surface
                    androidx.compose.material3.Surface(
                        onClick = {
                            onChange()
                            when (k) {
                                "del" -> pin = pin.dropLast(1)
                                "ok" -> if (pin.length >= 4) onSubmit(pin)
                                else -> if (pin.length < 8) {
                                    pin += k
                                }
                            }
                        },
                        shape = CircleShape, color = bg, modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            when (k) {
                                "del" -> Icon(Icons.AutoMirrored.Filled.Backspace, stringResource(R.string.delete), tint = fd.ink)
                                "ok" -> Text("OK", color = fd.onAccent, fontWeight = FontWeight.ExtraBold, style = TypeScale.lg)
                                else -> Text(k, color = fd.ink, style = TypeScale.xl, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

// ------------------------------------------------------------------ Security editor

class SecurityDraft(prefs: Prefs, bioOk: Boolean) {
    var fp by mutableStateOf(prefs.fingerprint && bioOk)
    var pinOn by mutableStateOf(prefs.hasPin)
    var passOn by mutableStateOf(prefs.hasPassword)
    var pin1 by mutableStateOf("")
    var pin2 by mutableStateOf("")
    var pass1 by mutableStateOf("")
    var pass2 by mutableStateOf("")
    var requireTwo by mutableStateOf(prefs.requireTwo)
    val count get() = listOf(fp, pinOn, passOn).count { it }

    /** Returns an error string resource, or null when saved. */
    fun save(prefs: Prefs): Int? {
        if (count == 0) return R.string.err_need_method
        if (pinOn && (!prefs.hasPin || pin1.isNotEmpty())) {
            if (pin1.length !in 4..8 || !pin1.all { it.isDigit() }) return R.string.err_pin_length
            if (pin1 != pin2) return R.string.err_pin_match
        }
        if (passOn && (!prefs.hasPassword || pass1.isNotEmpty())) {
            if (pass1.length < 6) return R.string.err_pass_length
            if (pass1 != pass2) return R.string.err_pass_match
        }
        prefs.fingerprint = fp
        if (!pinOn) prefs.setPin(null) else if (pin1.isNotEmpty()) prefs.setPin(pin1)
        if (!passOn) prefs.setPassword(null) else if (pass1.isNotEmpty()) prefs.setPassword(pass1)
        prefs.requireTwo = requireTwo && count >= 2
        return null
    }
}

@Composable
fun SecurityEditor(draft: SecurityDraft, prefs: Prefs, bioOk: Boolean) {
    val fd = LocalFd.current
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        FdCard {
            Column(Modifier.padding(16.dp)) {
                ToggleRow(Icons.Outlined.Fingerprint, stringResource(R.string.fingerprint),
                    if (bioOk) stringResource(R.string.fingerprint_sub) else stringResource(R.string.fingerprint_unavailable),
                    draft.fp, enabled = bioOk) { draft.fp = it }
            }
        }
        FdCard {
            Column(Modifier.padding(16.dp)) {
                ToggleRow(Icons.Outlined.Dialpad, stringResource(R.string.pin), stringResource(R.string.pin_sub), draft.pinOn) { draft.pinOn = it }
                if (draft.pinOn) {
                    if (prefs.hasPin) Text(stringResource(R.string.leave_blank_keep), color = fd.muted, style = TypeScale.xs)
                    SecretField(draft.pin1, { s -> if (s.length <= 8 && s.all { it.isDigit() }) draft.pin1 = s }, stringResource(R.string.new_pin), true)
                    SecretField(draft.pin2, { s -> if (s.length <= 8 && s.all { it.isDigit() }) draft.pin2 = s }, stringResource(R.string.confirm_pin), true)
                }
            }
        }
        FdCard {
            Column(Modifier.padding(16.dp)) {
                ToggleRow(Icons.Outlined.Key, stringResource(R.string.password), stringResource(R.string.password_sub), draft.passOn) { draft.passOn = it }
                if (draft.passOn) {
                    if (prefs.hasPassword) Text(stringResource(R.string.leave_blank_keep), color = fd.muted, style = TypeScale.xs)
                    SecretField(draft.pass1, { draft.pass1 = it }, stringResource(R.string.new_password), false)
                    SecretField(draft.pass2, { draft.pass2 = it }, stringResource(R.string.confirm_password), false)
                }
            }
        }
        FdCard {
            Column(Modifier.padding(16.dp)) {
                ToggleRow(Icons.Outlined.Lock, stringResource(R.string.require_two), stringResource(R.string.require_two_sub),
                    draft.requireTwo && draft.count >= 2, enabled = draft.count >= 2) { draft.requireTwo = it }
            }
        }
    }
}

@Composable
private fun SecretField(value: String, onChange: (String) -> Unit, label: String, numeric: Boolean) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.NumberPassword else KeyboardType.Password),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
    )
}

@Composable
fun ToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String?,
    checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit
) {
    val fd = LocalFd.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Icon(icon, null, tint = fd.accent, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = fd.ink, fontWeight = FontWeight.Bold, style = TypeScale.md)
            if (sub != null) Text(sub, color = fd.muted, style = TypeScale.xs)
        }
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

// ------------------------------------------------------------------ Onboarding

@Composable
fun SetupScreen(vm: AppViewModel) {
    val fd = LocalFd.current
    val ctx = LocalContext.current
    val bioOk = remember { biometricAvailable(ctx) }
    val draft = remember { SecurityDraft(vm.prefs, bioOk) }
    var error by remember { mutableStateOf<Int?>(null) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    Column(
        Modifier.fillMaxSize().background(fd.bg).statusBarsPadding().navigationBarsPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.welcome_title), color = fd.ink, style = TypeScale.xxl, fontWeight = FontWeight.ExtraBold)
        Text(stringResource(R.string.welcome_sub), color = fd.muted, style = TypeScale.sm)
        Text(stringResource(R.string.language), color = fd.ink, fontWeight = FontWeight.Bold)
        LanguagePicker()
        Text(stringResource(R.string.choose_lock), color = fd.ink, fontWeight = FontWeight.Bold)
        SecurityEditor(draft, vm.prefs, bioOk)
        error?.let { Text(stringResource(it), color = fd.red) }
        Button(
            onClick = {
                val e = draft.save(vm.prefs)
                error = e
                if (e == null) {
                    vm.prefs.onboarded = true
                    vm.unlock()
                    if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) { Text(stringResource(R.string.start)) }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun LanguagePicker() {
    val fd = LocalFd.current
    val lang = currentLanguage()
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("en" to "English", "ar" to "العربية").forEach { (tag, label) ->
            val sel = lang == tag
            OutlinedButton(
                onClick = { setLanguage(tag) },
                colors = if (sel) ButtonDefaults.outlinedButtonColors(containerColor = fd.accent.copy(alpha = 0.15f), contentColor = fd.accent)
                else ButtonDefaults.outlinedButtonColors(contentColor = fd.ink)
            ) { Text(label, fontWeight = FontWeight.Bold) }
        }
    }
}

// ------------------------------------------------------------------ Security settings screen

@Composable
fun SecurityScreen(vm: AppViewModel, onBack: () -> Unit) {
    val fd = LocalFd.current
    val ctx = LocalContext.current
    val bioOk = remember { biometricAvailable(ctx) }
    val draft = remember { SecurityDraft(vm.prefs, bioOk) }
    var error by remember { mutableStateOf<Int?>(null) }
    Scaffold(
        containerColor = fd.bg,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.lock_methods)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = fd.bg)
            )
        }
    ) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SecurityEditor(draft, vm.prefs, bioOk)
            error?.let { Text(stringResource(it), color = fd.red) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onBack) { Text(stringResource(R.string.cancel)) }
                Spacer(Modifier.weight(1f))
                Button(onClick = {
                    val e = draft.save(vm.prefs); error = e
                    if (e == null) { vm.toast(R.string.saved); onBack() }
                }) { Text(stringResource(R.string.save)) }
            }
        }
    }
}
