package com.aminx.familydocs.ui

import android.content.Context
import com.aminx.familydocs.ui.theme.TypeScale
import android.content.ContextWrapper
import android.content.Intent
import android.provider.CalendarContract
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.ui.layout.layout
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aminx.familydocs.R
import com.aminx.familydocs.data.AppData
import com.aminx.familydocs.data.Countries
import com.aminx.familydocs.data.Doc
import com.aminx.familydocs.data.DocTypes
import com.aminx.familydocs.data.Person
import com.aminx.familydocs.data.Status
import com.aminx.familydocs.data.Vault
import com.aminx.familydocs.data.daysLeft
import com.aminx.familydocs.data.initialsOf
import com.aminx.familydocs.data.statusOf
import com.aminx.familydocs.scan.Images
import com.aminx.familydocs.ui.theme.AvatarColors
import com.aminx.familydocs.ui.theme.LocalFd
import com.aminx.familydocs.ui.theme.statusBg
import com.aminx.familydocs.ui.theme.statusFg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

fun Context.findActivity(): AppCompatActivity {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is AppCompatActivity) return c
        c = c.baseContext
    }
    throw IllegalStateException("No activity")
}

@Composable
fun formatDate(date: LocalDate?): String {
    if (date == null) return stringResource(R.string.no_expiry)
    val locale = LocalConfiguration.current.locales[0]
    return date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
}

@Composable
fun daysText(expiry: LocalDate?): String {
    val d = daysLeft(expiry) ?: return stringResource(R.string.no_expiry)
    return when {
        d < 0 -> stringResource(R.string.expired)
        d == 0L -> stringResource(R.string.today)
        d < 60 -> stringResource(R.string.days_left, d.toInt())
        d < 730 -> stringResource(R.string.months_left, (d / 30).toInt())
        else -> stringResource(R.string.years_left, (d / 365).toInt())
    }
}

@Composable
fun typeName(data: AppData, key: String): String = DocTypes.name(LocalContext.current, data, key)

@Composable
fun countryLabel(code: String): String = Countries.label(code, LocalConfiguration.current.locales[0])

@Composable
fun countryName(code: String): String = Countries.name(code, LocalConfiguration.current.locales[0])

/** Searchable list of all countries; codes already used in the app are pinned first. */
@Composable
fun CountryPickerDialog(data: AppData, current: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val fd = LocalFd.current
    val locale = LocalConfiguration.current.locales[0]
    var query by remember { mutableStateOf("") }
    val used = (data.persons.map { it.primaryCountry } + data.docs.map { it.country } + listOf("QA", "DZ")).filter { it.isNotBlank() }
    val all = remember(locale, used) { Countries.all(locale, used) }
    val q = query.trim().lowercase()
    val shown = if (q.isEmpty()) all else all.filter { (code, name) -> name.lowercase().contains(q) || code.lowercase() == q }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.country)) },
        text = {
            Column {
                OutlinedTextField(
                    query, { query = it }, singleLine = true, placeholder = { Text(stringResource(R.string.search_country)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 384.dp)) {
                    item {
                        Row(
                            Modifier.fillMaxWidth().clickable { onPick("") }.padding(vertical = 16.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) { Text(stringResource(R.string.no_country), color = fd.muted, modifier = Modifier.weight(1f)); if (current.isBlank()) Text("✓", color = fd.accent) }
                    }
                    items(shown, key = { it.first }) { (code, name) ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onPick(code) }.padding(vertical = 16.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(Countries.flag(code), style = TypeScale.lg)
                            Spacer(Modifier.width(16.dp))
                            Text(name, color = fd.ink, modifier = Modifier.weight(1f))
                            if (code == current) Text("✓", color = fd.accent, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

/** Read-only field that opens the country picker. */
@Composable
fun CountryField(data: AppData, code: String, label: String, onChange: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val fd = LocalFd.current
    Surface(
        onClick = { open = true }, shape = RoundedCornerShape(16.dp), color = fd.surface,
        border = BorderStroke(1.dp, fd.muted.copy(alpha = 0.5f)), modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(label, color = fd.muted, style = TypeScale.xs)
            Text(if (code.isBlank()) stringResource(R.string.no_country) else countryLabel(code), color = fd.ink, style = TypeScale.md)
        }
    }
    if (open) CountryPickerDialog(data, code, onDismiss = { open = false }) { open = false; onChange(it) }
}

@Composable
fun StatusChip(expiry: LocalDate?, text: String = daysText(expiry)) {
    val fd = LocalFd.current
    val s = statusOf(expiry)
    Text(
        text,
        color = fd.statusFg(s),
        style = TypeScale.xs,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(fd.statusBg(s))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@Composable
fun Avatar(person: Person, size: Dp = 48.dp, status: Status? = null) {
    val fd = LocalFd.current
    val color = AvatarColors[person.colorIndex.mod(AvatarColors.size)]
    Box(Modifier.size(size)) {
        Box(
            Modifier
                .size(size)
                .clip(RoundedCornerShape(if (size >= 56.dp) 24.dp else 16.dp))
                .background(color.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                initialsOf(person.fullName), color = color, fontWeight = FontWeight.ExtraBold,
                style = if (size >= 64.dp) TypeScale.lg else if (size >= 48.dp) TypeScale.md else TypeScale.sm
            )
        }
        if (status != null && status != Status.NONE && status != Status.VALID) {
            Box(
                Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = 4.dp).size(16.dp).clip(CircleShape)
                    .background(fd.surface).padding(4.dp).clip(CircleShape).background(fd.statusFg(status))
            )
        }
    }
}

@Composable
fun FdCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val fd = LocalFd.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = fd.surface,
        border = BorderStroke(1.dp, fd.border),
        onClick = onClick ?: {},
        enabled = onClick != null
    ) { content() }
}

@Composable
fun PersonCard(data: AppData, person: Person, onClick: () -> Unit) {
    val fd = LocalFd.current
    val docs = data.activeDocs(person.id)
    val next = docs.firstOrNull { it.expiry != null }
    FdCard(onClick = onClick) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(person, status = next?.let { statusOf(it.expiry) })
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    person.fullName, color = fd.ink, fontWeight = FontWeight.ExtraBold, style = TypeScale.lg,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                if (person.primaryCountry.isNotBlank()) Text(
                    countryLabel(person.primaryCountry), color = fd.accent, style = TypeScale.xs,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                val sub = if (person.relation.isBlank()) stringResource(R.string.doc_count, docs.size)
                else stringResource(R.string.person_sub, person.relation, docs.size)
                Text(sub, color = fd.muted, style = TypeScale.sm, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                if (next != null) {
                    StatusChip(next.expiry)
                    Spacer(Modifier.height(8.dp))
                    Text(formatDate(next.expiry), color = fd.muted, style = TypeScale.xs, fontWeight = FontWeight.SemiBold)
                } else {
                    Text(stringResource(R.string.no_docs_short), color = fd.muted, style = TypeScale.xs)
                }
            }
        }
    }
}

@Composable
fun DocRow(data: AppData, doc: Doc, showPerson: Boolean, onClick: () -> Unit) {
    val fd = LocalFd.current
    FdCard(onClick = onClick) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(56.dp, 64.dp).clip(RoundedCornerShape(8.dp)).background(fd.surface2),
                contentAlignment = Alignment.Center
            ) {
                val first = doc.pages.firstOrNull()
                if (first != null) PageImage(first, 300, Modifier.size(56.dp, 64.dp), ContentScale.Crop)
                else Icon(Icons.Outlined.EditNote, null, tint = fd.muted)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    (if (doc.country.isNotBlank()) Countries.flag(doc.country) + " " else "") + typeName(data, doc.type),
                    color = fd.ink, fontWeight = FontWeight.Bold, style = TypeScale.md,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                val line = buildList {
                    if (showPerson) data.person(doc.personId)?.fullName?.let { add(it) }
                    if (doc.number.isNotBlank()) add(doc.number)
                }.joinToString(" · ")
                if (line.isNotBlank()) Text(line, color = fd.muted, style = TypeScale.sm, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (doc.type == DocTypes.OLD_PASSPORT) stringResource(R.string.pages_count, doc.pages.size) else formatDate(doc.expiry),
                    color = fd.muted, style = TypeScale.xs, fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.width(8.dp))
            if (doc.expiry != null) StatusChip(doc.expiry)
        }
    }
}

@Composable
fun PageImage(pageId: String, maxDim: Int, modifier: Modifier, scale: ContentScale = ContentScale.Fit) {
    val ctx = LocalContext.current
    val fd = LocalFd.current
    val bmp by produceState<ImageBitmap?>(null, pageId, maxDim) {
        value = withContext(Dispatchers.IO) {
            runCatching { Images.decodeSampled(Vault.readPage(ctx, pageId), maxDim)?.asImageBitmap() }.getOrNull()
        }
    }
    val b = bmp
    if (b != null) Image(b, null, modifier, contentScale = scale)
    else Box(modifier.background(fd.surface2))
}

@Composable
fun BytesImage(bytes: ByteArray, maxDim: Int, modifier: Modifier, scale: ContentScale = ContentScale.Fit) {
    val fd = LocalFd.current
    val bmp by produceState<ImageBitmap?>(null, bytes) {
        value = withContext(Dispatchers.IO) { Images.decodeSampled(bytes, maxDim)?.asImageBitmap() }
    }
    val b = bmp
    if (b != null) Image(b, null, modifier, contentScale = scale)
    else Box(modifier.background(fd.surface2))
}


/** Frosted glass layer: a light gradient tint plus a highlight edge that fades from top-left. */
fun Modifier.glass(shape: Shape, strength: Float = 1f): Modifier = this
    .clip(shape)
    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f * strength), Color.White.copy(alpha = 0.06f * strength))))
    .border(
        1.dp,
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.38f * strength), Color.White.copy(alpha = 0.06f * strength), Color.White.copy(alpha = 0.14f * strength))),
        shape
    )

/** Glass for bars that float over app content in either theme. */
fun Modifier.glassBar(fd: com.aminx.familydocs.ui.theme.FdColors, shape: Shape): Modifier = this
    .clip(shape)
    .background(Brush.verticalGradient(listOf(fd.surface2.copy(alpha = 0.92f), fd.surface.copy(alpha = 0.86f))))
    .border(
        1.dp,
        Brush.verticalGradient(
            if (fd.dark) listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f))
            else listOf(Color.White, fd.ink.copy(alpha = 0.10f))
        ),
        shape
    )

/** Lets a child of a padded list reach both screen edges. */
fun Modifier.bleedHorizontal(bleed: Dp): Modifier = layout { measurable, constraints ->
    val px = bleed.roundToPx()
    val w = constraints.maxWidth + 2 * px
    val placeable = measurable.measure(constraints.copy(minWidth = w, maxWidth = w))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-px, 0) }
}

/** Full-bleed home hero: edge to edge, under the status bar, holding the header and the renewal summary. */
@Composable
fun HomeHero(data: AppData, greeting: String, onLock: () -> Unit, onOpen: () -> Unit) {
    val fd = LocalFd.current
    val active = data.docs.filter { !it.archived && it.expiry != null }
    val attention = active.filter { statusOf(it.expiry) in setOf(Status.SOON, Status.URGENT, Status.EXPIRED) }
        .sortedBy { it.expiry }
    val fraction = if (active.isEmpty()) 0f else attention.size.toFloat() / active.size
    val shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(fd.heroStart, fd.heroEnd)))
    ) {
        // Back layer: ambient light. Glows drift slowly and the main one takes the colour of the most urgent status.
        val ambient = ambientColor(attention.firstOrNull()?.let { statusOf(it.expiry) }, fd)
        val phase = rememberAmbientPhase()
        Canvas(Modifier.matchParentSize()) {
            val w = size.width; val h = size.height
            val main = Offset(w * (0.88f + 0.06f * kotlin.math.sin(phase.value)), h * (0.12f + 0.06f * kotlin.math.cos(phase.value)))
            drawCircle(Brush.radialGradient(listOf(ambient.copy(alpha = 0.50f), Color.Transparent), center = main, radius = w * 0.6f), radius = w * 0.6f, center = main)
            val blue = Offset(w * (0.06f + 0.05f * kotlin.math.cos(phase.value * 0.8f)), h * (0.86f + 0.05f * kotlin.math.sin(phase.value * 0.8f)))
            drawCircle(Brush.radialGradient(listOf(Color(0xFF3B82F6).copy(alpha = 0.38f), Color.Transparent), center = blue, radius = w * 0.6f), radius = w * 0.6f, center = blue)
            val gold = Offset(w * (0.5f + 0.12f * kotlin.math.sin(phase.value * 0.6f + 1f)), h * (0.5f + 0.08f * kotlin.math.cos(phase.value * 0.6f)))
            drawCircle(Brush.radialGradient(listOf(fd.accent.copy(alpha = 0.20f), Color.Transparent), center = gold, radius = w * 0.4f), radius = w * 0.4f, center = gold)
        }
        Column(Modifier.statusBarsPadding().padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 32.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(greeting, color = fd.heroMuted, style = TypeScale.sm, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.family_vault), color = fd.heroInk, style = TypeScale.xxl, fontWeight = FontWeight.ExtraBold)
                }
                Surface(
                    onClick = onLock, shape = RoundedCornerShape(16.dp), color = Color.Transparent,
                    modifier = Modifier.size(48.dp).glass(RoundedCornerShape(16.dp))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Lock, stringResource(R.string.lock_app), tint = fd.accent, modifier = Modifier.size(24.dp))
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(24.dp)).clickable(onClick = onOpen).padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(64.dp)) {
                        val sw = 8.dp.toPx()
                        val inset = sw / 2
                        val arcSize = Size(size.width - sw, size.height - sw)
                        drawArc(Color.White.copy(alpha = 0.16f), 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(sw))
                        drawArc(fd.accent, -90f, 360f * fraction, false, Offset(inset, inset), arcSize, style = Stroke(sw, cap = StrokeCap.Round))
                    }
                    Text("${attention.size}", color = fd.heroInk, style = TypeScale.lg, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (attention.isEmpty()) stringResource(R.string.hero_all_good)
                        else stringResource(R.string.hero_need_renewal, attention.size),
                        color = fd.heroInk, style = TypeScale.lg, fontWeight = FontWeight.ExtraBold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Shield, null, tint = fd.accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            stringResource(R.string.stats_line, data.persons.size, data.docs.count { !it.archived }),
                            color = fd.heroMuted, style = TypeScale.xs
                        )
                    }
                }
            }
            if (attention.isEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.hero_all_good_sub), color = fd.heroMuted, style = TypeScale.sm)
            } else {
                Spacer(Modifier.height(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    attention.take(3).forEach { d ->
                        Row(
                            Modifier.fillMaxWidth().glass(RoundedCornerShape(16.dp), 0.9f)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Dot(fd.statusFgOnHero(statusOf(d.expiry)))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                (data.person(d.personId)?.fullName ?: "") + " · " + typeName(data, d.type),
                                color = fd.heroInk, style = TypeScale.sm, fontWeight = FontWeight.SemiBold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(daysText(d.expiry), color = fd.statusFgOnHero(statusOf(d.expiry)), style = TypeScale.sm, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    if (attention.size > 3) Text(stringResource(R.string.and_more, attention.size - 3), color = fd.heroMuted, style = TypeScale.xs)
                }
            }
            }
        }
    }
}

/** Colour of the ambient light: the most urgent status, else a calm teal. */
fun ambientColor(worst: Status?, fd: com.aminx.familydocs.ui.theme.FdColors): Color = when (worst) {
    Status.EXPIRED, Status.URGENT -> Color(0xFFEF4444)
    Status.SOON -> Color(0xFFF59E0B)
    else -> Color(0xFF14B8A6)
}

/** A slowly turning angle (one loop every 20 s) that drives the drifting glows. Stays still when the phone turns animations off. */
@Composable
fun rememberAmbientPhase(): State<Float> {
    val ctx = LocalContext.current
    val motion = remember {
        runCatching { android.provider.Settings.Global.getFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }.getOrDefault(1f) > 0f
    }
    if (!motion) return remember { mutableFloatStateOf(0.8f) }
    val t = rememberInfiniteTransition(label = "ambient")
    // Read only inside draw blocks, so the glow redraws without recomposing the screen
    return t.animateFloat(
        initialValue = 0f, targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(20_000, easing = LinearEasing), RepeatMode.Restart), label = "phase"
    )
}

/** Status colours that stay readable on the navy hero in both themes. */
private fun com.aminx.familydocs.ui.theme.FdColors.statusFgOnHero(s: Status): Color = when (s) {
    Status.VALID -> Color(0xFF7CE9BF)
    Status.SOON -> Color(0xFFF5C56E)
    Status.URGENT, Status.EXPIRED -> Color(0xFFF7A3A3)
    Status.NONE -> heroMuted
}

@Composable
private fun HeroStat(modifier: Modifier, value: String, label: String) {
    val fd = LocalFd.current
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.08f))
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(value, color = fd.heroInk, style = TypeScale.lg, fontWeight = FontWeight.ExtraBold)
        Text(label, color = fd.heroMuted, style = TypeScale.xs)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    val fd = LocalFd.current
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = fd.ink, fontWeight = FontWeight.ExtraBold, style = TypeScale.lg, modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable
fun IconSquare(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, tint: Color, onClick: () -> Unit) {
    val fd = LocalFd.current
    Surface(
        onClick = onClick, shape = RoundedCornerShape(16.dp), color = fd.surface,
        border = BorderStroke(1.dp, fd.border), modifier = Modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, desc, tint = tint, modifier = Modifier.size(24.dp)) }
    }
}

@Composable
fun Dot(color: Color, size: Dp = 8.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(color))
}

fun calendarIntent(title: String, description: String, date: LocalDate): Intent {
    val start = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    return Intent(Intent.ACTION_INSERT)
        .setData(CalendarContract.Events.CONTENT_URI)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, start + 86_400_000L)
        .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
        .putExtra(CalendarContract.Events.TITLE, title)
        .putExtra(CalendarContract.Events.DESCRIPTION, description)
}
