package com.aminx.familydocs.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aminx.familydocs.data.Status

@Immutable
data class FdColors(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroInk: Color,
    val heroMuted: Color,
    val heroBorder: Color,
    val border: Color,
    val green: Color, val greenBg: Color,
    val amber: Color, val amberBg: Color,
    val red: Color, val redBg: Color,
    val dark: Boolean
)

val DarkFd = FdColors(
    bg = Color(0xFF0B1220), surface = Color(0xFF131C2E), surface2 = Color(0xFF1B2640),
    ink = Color(0xFFF3F5FA), muted = Color(0xFF94A0BA),
    accent = Color(0xFFE8B54D), onAccent = Color(0xFF1A1203),
    heroStart = Color(0xFF22325A), heroEnd = Color(0xFF0F1729),
    heroInk = Color(0xFFF3F5FA), heroMuted = Color(0xFFB9C3DA), heroBorder = Color(0x59E8B54D),
    border = Color(0x12FFFFFF),
    green = Color(0xFF7CE9BF), greenBg = Color(0x2434D399),
    amber = Color(0xFFF5C56E), amberBg = Color(0x26F5B43C),
    red = Color(0xFFF7A3A3), redBg = Color(0x29EF4444),
    dark = true
)

val LightFd = FdColors(
    bg = Color(0xFFF4F5F9), surface = Color(0xFFFFFFFF), surface2 = Color(0xFFEDF0F6),
    ink = Color(0xFF121A2E), muted = Color(0xFF5A6378),
    accent = Color(0xFFA9761A), onAccent = Color(0xFFFFFFFF),
    heroStart = Color(0xFF22325A), heroEnd = Color(0xFF0F1729),
    heroInk = Color(0xFFF3F5FA), heroMuted = Color(0xFFB9C3DA), heroBorder = Color(0x59E8B54D),
    border = Color(0x14121A2E),
    green = Color(0xFF065F46), greenBg = Color(0xFFD1FAE5),
    amber = Color(0xFF8A3B0B), amberBg = Color(0xFFFEF3C7),
    red = Color(0xFF991B1B), redBg = Color(0xFFFEE2E2),
    dark = false
)

val LocalFd = staticCompositionLocalOf { DarkFd }

val AvatarColors = listOf(
    Color(0xFFF59E0B), Color(0xFFEC4899), Color(0xFF38BDF8), Color(0xFFA78BFA),
    Color(0xFF34D399), Color(0xFFF97316), Color(0xFF60A5FA), Color(0xFFF472B6)
)

fun FdColors.statusFg(s: Status): Color = when (s) {
    Status.VALID -> green
    Status.SOON -> amber
    Status.URGENT, Status.EXPIRED -> red
    Status.NONE -> muted
}

fun FdColors.statusBg(s: Status): Color = when (s) {
    Status.VALID -> greenBg
    Status.SOON -> amberBg
    Status.URGENT, Status.EXPIRED -> redBg
    Status.NONE -> surface2
}

@Composable
fun FamilyDocsTheme(dark: Boolean, content: @Composable () -> Unit) {
    val c = if (dark) DarkFd else LightFd
    val scheme = if (dark) darkColorScheme(
        primary = c.accent, onPrimary = c.onAccent,
        secondary = c.accent, onSecondary = c.onAccent,
        background = c.bg, onBackground = c.ink,
        surface = c.surface, onSurface = c.ink,
        surfaceVariant = c.surface2, onSurfaceVariant = c.muted,
        surfaceContainerLowest = c.bg, surfaceContainerLow = c.surface,
        surfaceContainer = c.surface, surfaceContainerHigh = c.surface2, surfaceContainerHighest = c.surface2,
        outline = c.muted, outlineVariant = c.border,
        error = c.red, onError = Color.Black
    ) else lightColorScheme(
        primary = c.accent, onPrimary = c.onAccent,
        secondary = c.accent, onSecondary = c.onAccent,
        background = c.bg, onBackground = c.ink,
        surface = c.surface, onSurface = c.ink,
        surfaceVariant = c.surface2, onSurfaceVariant = c.muted,
        surfaceContainerLowest = c.surface, surfaceContainerLow = c.surface,
        surfaceContainer = c.surface, surfaceContainerHigh = c.surface2, surfaceContainerHighest = c.surface2,
        outline = c.muted, outlineVariant = c.border,
        error = c.red, onError = Color.White
    )
    val typo = Typography(
        displaySmall = TypeScale.xxl.copy(fontWeight = FontWeight.ExtraBold),
        headlineMedium = TypeScale.xxl.copy(fontWeight = FontWeight.ExtraBold),
        headlineSmall = TypeScale.xl.copy(fontWeight = FontWeight.Bold),
        titleLarge = TypeScale.lg.copy(fontWeight = FontWeight.ExtraBold),
        titleMedium = TypeScale.md.copy(fontWeight = FontWeight.Bold),
        titleSmall = TypeScale.sm.copy(fontWeight = FontWeight.Bold),
        bodyLarge = TypeScale.md,
        bodyMedium = TypeScale.sm,
        bodySmall = TypeScale.xs,
        labelLarge = TypeScale.sm.copy(fontWeight = FontWeight.Bold),
        labelMedium = TypeScale.xs.copy(fontWeight = FontWeight.SemiBold),
        labelSmall = TypeScale.xs.copy(fontWeight = FontWeight.SemiBold)
    )
    CompositionLocalProvider(LocalFd provides c) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typo,
            shapes = Shapes(
                small = RoundedCornerShape(16.dp),
                medium = RoundedCornerShape(16.dp),
                large = RoundedCornerShape(24.dp),
                extraLarge = RoundedCornerShape(32.dp)
            ),
            content = content
        )
    }
}

/**
 * Type scale: six steps, roughly x1.25, every line height on the 4/8dp grid.
 * xs 12/16 captions · sm 14/20 secondary text · md 16/24 body · lg 20/28 titles · xl 24/32 headings · xxl 32/40 screen titles and key numbers.
 */
object TypeScale {
    val xs = TextStyle(fontSize = 12.sp, lineHeight = 16.sp)
    val sm = TextStyle(fontSize = 14.sp, lineHeight = 20.sp)
    val md = TextStyle(fontSize = 16.sp, lineHeight = 24.sp)
    val lg = TextStyle(fontSize = 20.sp, lineHeight = 28.sp)
    val xl = TextStyle(fontSize = 24.sp, lineHeight = 32.sp)
    val xxl = TextStyle(fontSize = 32.sp, lineHeight = 40.sp)
}

/**
 * 8-point grid. Every spacing, padding, size and corner radius in the UI is a multiple of 8dp,
 * with 4dp as the only half-step (tight gaps inside badges and chips). Borders stay 1dp.
 */
object Grid {
    val half = 4.dp
    val x1 = 8.dp
    val x2 = 16.dp
    val x3 = 24.dp
    val x4 = 32.dp
    val x5 = 40.dp
    val x6 = 48.dp
    val x7 = 56.dp
    val x8 = 64.dp
}
