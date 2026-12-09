package fr.notepro.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.notepro.app.R

// ---------------------------------------------------------------- Couleurs fixes

/** Vert sarcelle du bandeau (identique en mode clair et sombre). */
val Green = Color(0xFF018670)
val Yellow = Color(0xFFF9CC4C)
val Danger = Color(0xFFD9534F)
val Orange = Color(0xFFE67E22)
val Pink = Color(0xFFE89C9F)
val InfoBlue = Color(0xFF024A7B)
val GradeBox = Color(0xFF00584D)

// ---------------------------------------------------------------- Palette clair / sombre

data class NpPalette(
    val dark: Boolean,
    val background: Color,   // fond des sections
    val gap: Color,          // séparation entre sections
    val surface: Color,      // cartes
    val surfaceAlt: Color,   // fonds secondaires (sous-menus, en-têtes de carte)
    val border: Color,
    val divider: Color,
    val text: Color,
    val textSoft: Color,
    val accent: Color,       // titres de section (vert menthe en sombre)
    val accentBg: Color,     // fond d'élément sélectionné
    val highlight: Color,    // cours en cours
    val track: Color,        // pistes de barres, points inactifs
    val dateTile: Color,
)

val DarkPalette = NpPalette(
    dark = true,
    background = Color(0xFF282828), gap = Color(0xFF1C1C1C), surface = Color(0xFF2F2F2F),
    surfaceAlt = Color(0xFF242424), border = Color(0xFF3C3C3C), divider = Color(0xFF3A3A3A),
    text = Color(0xFFF2F2F2), textSoft = Color(0xFFB4B4B4), accent = Color(0xFFB8EBDD),
    accentBg = Color(0xFF00584D), highlight = Color(0xFF343434), track = Color(0xFF4A4A4A),
    dateTile = Color(0xFF03463D),
)

val LightPalette = NpPalette(
    dark = false,
    background = Color(0xFFFFFFFF), gap = Color(0xFFEDEDED), surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0xFFF5F5F5), border = Color(0xFFDADADA), divider = Color(0xFFE6E6E6),
    text = Color(0xFF232323), textSoft = Color(0xFF6B6B6B), accent = Color(0xFF01705D),
    accentBg = Color(0xFFD9F1EB), highlight = Color(0xFFEFEFEF), track = Color(0xFFE0E0E0),
    dateTile = Color(0xFF018670),
)

val LocalPalette = staticCompositionLocalOf { DarkPalette }

val GreenDark: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.accent
val GreenLight: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.accentBg
val Background: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.background
val Gap: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.gap
val CardSurface: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.surface
val SurfaceAlt: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.surfaceAlt
val CardBorder: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.border
val DividerColor: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.divider
val TextMain: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.text
val TextSoft: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.textSoft
val Highlight: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.highlight
val Track: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.track
val DateTile: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.dateTile
val IsDark: Boolean @Composable @ReadOnlyComposable get() = LocalPalette.current.dark

// ---------------------------------------------------------------- Police

val Montserrat = FontFamily(
    Font(R.font.montserrat_regular, FontWeight.Normal),
    Font(R.font.montserrat_medium, FontWeight.Medium),
    Font(R.font.montserrat_bold, FontWeight.SemiBold),
    Font(R.font.montserrat_bold, FontWeight.Bold),
)

private val Base = Typography()
private fun TextStyle.m() = copy(fontFamily = Montserrat)

private val Type = Typography(
    displayLarge = Base.displayLarge.m(), displayMedium = Base.displayMedium.m(), displaySmall = Base.displaySmall.m(),
    headlineLarge = Base.headlineLarge.m(), headlineMedium = Base.headlineMedium.m(), headlineSmall = Base.headlineSmall.m(),
    titleLarge = TextStyle(fontFamily = Montserrat, fontSize = 19.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontFamily = Montserrat, fontSize = 16.sp, fontWeight = FontWeight.Medium),
    titleSmall = TextStyle(fontFamily = Montserrat, fontSize = 14.sp, fontWeight = FontWeight.Bold),
    bodyLarge = TextStyle(fontFamily = Montserrat, fontSize = 15.sp),
    bodyMedium = TextStyle(fontFamily = Montserrat, fontSize = 14.sp),
    bodySmall = TextStyle(fontFamily = Montserrat, fontSize = 12.5.sp),
    labelLarge = Base.labelLarge.m(), labelMedium = Base.labelMedium.m(),
    labelSmall = TextStyle(fontFamily = Montserrat, fontSize = 11.sp, fontWeight = FontWeight.Medium),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(14.dp),
)

private fun scheme(p: NpPalette) = if (p.dark) darkColorScheme(
    primary = Green, onPrimary = Color.White,
    primaryContainer = p.accentBg, onPrimaryContainer = p.accent,
    secondary = Green, onSecondary = Color.White,
    secondaryContainer = p.accentBg, onSecondaryContainer = p.accent,
    tertiary = Yellow,
    background = p.background, onBackground = p.text,
    surface = p.surface, onSurface = p.text,
    surfaceVariant = p.surfaceAlt, onSurfaceVariant = p.textSoft,
    surfaceContainer = p.surface, surfaceContainerLow = p.surface, surfaceContainerLowest = p.background,
    surfaceContainerHigh = Color(0xFF333333), surfaceContainerHighest = Color(0xFF3A3A3A),
    surfaceTint = Color.Transparent, outline = Color(0xFF6A6A6A), outlineVariant = p.border, error = Danger,
) else lightColorScheme(
    primary = Green, onPrimary = Color.White,
    primaryContainer = p.accentBg, onPrimaryContainer = p.accent,
    secondary = Green, onSecondary = Color.White,
    secondaryContainer = p.accentBg, onSecondaryContainer = p.accent,
    tertiary = Yellow,
    background = p.background, onBackground = p.text,
    surface = p.surface, onSurface = p.text,
    surfaceVariant = p.surfaceAlt, onSurfaceVariant = p.textSoft,
    surfaceContainer = Color.White, surfaceContainerLow = Color.White, surfaceContainerLowest = Color.White,
    surfaceContainerHigh = Color.White, surfaceContainerHighest = Color(0xFFF1F1F1),
    surfaceTint = Color.Transparent, outline = Color(0xFFBDBDBD), outlineVariant = p.border, error = Danger,
)

/** themeMode : "system", "dark" ou "light". */
@Composable
fun NoteproTheme(themeMode: String = "system", content: @Composable () -> Unit) {
    val dark = when (themeMode) { "dark" -> true; "light" -> false; else -> isSystemInDarkTheme() }
    val palette = if (dark) DarkPalette else LightPalette
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = scheme(palette), typography = Type, shapes = AppShapes, content = content)
    }
}

/** Profil courant, accessible partout (libellés des semaines, etc.). */
val LocalProfile = androidx.compose.runtime.compositionLocalOf { fr.notepro.app.data.Profile() }
