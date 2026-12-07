package com.fallbracelet.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** FallSafe design tokens (design system project/tokens.json), one to one. */
object Tokens {
    val Bg = Color(0xFF0C0F14)
    val Card = Color(0xFF161B22)
    val Line = Color(0xFF30363D)
    val Text = Color(0xFFE6EDF3)
    val Soft = Color(0xFFC9D1D9)
    val Muted = Color(0xFF8D96A0)
    val Accent = Color(0xFF4F8CFF)
    val AccentSoft = Color(0x244F8CFF) // 14%
    /** Dark ink for labels on accent / ok / bad / warn fills (white on accent is only 3.2:1). */
    val OnAccent = Color(0xFF0C0F14)
    val Ok = Color(0xFF3FB950)
    val OkSoft = Color(0x243FB950)
    val Bad = Color(0xFFF85149)
    val BadSoft = Color(0x24F85149)
    val Warn = Color(0xFFF2C14E)
    val WarnSoft = Color(0x24F2C14E)

    const val OpacityInactive = 0.35f
    val Radius = 14.dp
    val Gutter = 18.dp // space-5
    val TouchMin = 48.dp
    val TouchElder = 64.dp
    val MarkSize = 26.dp
}

/** Tokens Material's color scheme has no slot for. */
@Immutable
data class ExtraColors(
    val muted: Color = Tokens.Muted,
    val soft: Color = Tokens.Soft,
    val border: Color = Tokens.Line,
)

val LocalExtraColors = staticCompositionLocalOf { ExtraColors() }

private val scheme = darkColorScheme(
    primary = Tokens.Accent,
    onPrimary = Tokens.OnAccent,
    primaryContainer = Tokens.AccentSoft,
    onPrimaryContainer = Tokens.Text,
    secondary = Tokens.Accent,
    onSecondary = Tokens.OnAccent,
    secondaryContainer = Tokens.AccentSoft,
    onSecondaryContainer = Tokens.Text,
    tertiary = Tokens.Ok,
    background = Tokens.Bg,
    onBackground = Tokens.Text,
    surface = Tokens.Bg,
    onSurface = Tokens.Text,
    surfaceVariant = Tokens.Card,
    onSurfaceVariant = Tokens.Muted,
    surfaceContainerLowest = Tokens.Bg,
    surfaceContainerLow = Tokens.Card,
    surfaceContainer = Tokens.Card,
    surfaceContainerHigh = Tokens.Card,
    surfaceContainerHighest = Tokens.Line,
    outline = Tokens.Muted, // control edges must be visible; `line` is decoration only
    outlineVariant = Tokens.Line,
    error = Tokens.Bad,
    onError = Tokens.OnAccent,
    errorContainer = Tokens.BadSoft,
    onErrorContainer = Tokens.Bad,
)

val Mono = FontFamily.Monospace

/** Figures always use tabular numerals. */
private const val TNUM = "tnum"

object Type {
    val Display = TextStyle(fontSize = 40.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.02).em)
    val H2 = TextStyle(fontSize = 28.sp, lineHeight = 31.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.01).em)
    val Stat = TextStyle(fontSize = 26.sp, lineHeight = 31.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = TNUM)
    val Title = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.01).em)
    val Lead = TextStyle(fontSize = 18.sp, lineHeight = 28.sp)
    val Body = TextStyle(fontSize = 16.sp, lineHeight = 24.8.sp, fontFeatureSettings = TNUM)
    val Label = TextStyle(fontSize = 14.sp, lineHeight = 21.7.sp, fontFeatureSettings = TNUM)
    val Caption = TextStyle(fontSize = 13.sp, lineHeight = 20.sp, fontFeatureSettings = TNUM)
    val Chip = TextStyle(fontSize = 12.5.sp, lineHeight = 17.5.sp, fontFeatureSettings = TNUM)
    val Eyebrow = TextStyle(fontSize = 12.sp, lineHeight = 16.8.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.14.em)
    val Th = TextStyle(fontSize = 12.sp, lineHeight = 16.8.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.08.em)
    val Code = TextStyle(fontSize = 14.sp, lineHeight = 21.7.sp, fontFamily = Mono)
}

private val typography = Typography(
    displaySmall = Type.Display,
    headlineLarge = Type.Display,
    headlineMedium = Type.H2,
    headlineSmall = Type.Stat,
    titleLarge = Type.Title,
    titleMedium = Type.Body.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = Type.Label.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = Type.Body,
    bodyMedium = Type.Body,
    bodySmall = Type.Caption,
    labelLarge = Type.Label.copy(fontWeight = FontWeight.SemiBold),
    labelMedium = Type.Chip,
    labelSmall = Type.Th,
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(Tokens.Radius),
    small = RoundedCornerShape(Tokens.Radius),
    medium = RoundedCornerShape(Tokens.Radius),
    large = RoundedCornerShape(Tokens.Radius),
    extraLarge = RoundedCornerShape(Tokens.Radius),
)

@Composable
fun FallBraceletTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalExtraColors provides ExtraColors()) {
        MaterialTheme(colorScheme = scheme, typography = typography, shapes = shapes, content = content)
    }
}

object AppTheme {
    val extra: ExtraColors @Composable get() = LocalExtraColors.current
}
