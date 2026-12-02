package eu.monniot.sudoku.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import eu.monniot.sudoku.R

/**
 * Colour tokens of the design canvas (Material 3 style). The light values come
 * straight from the canvas; the dark ones were derived from them with the same
 * hue (the canvas only designed light).
 */
@Immutable
data class SudokuColors(
    val bg: Color,
    val surface: Color,
    val container: Color,
    val containerHigh: Color,
    val outline: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val text: Color,
    val muted: Color,
    val thickLine: Color,
    val thinLine: Color,
    val given: Color,
    val entered: Color,
    val note: Color,
    val selected: Color,
    val sameDigit: Color,
    val peer: Color,
    val error: Color,
    val errorBg: Color,
    val keyBg: Color,
    val keyText: Color,
    /** Background of the progress track on the Continue card. */
    val track: Color,
)

val LightColors = SudokuColors(
    bg = Color(0xFFF7F8FD),
    surface = Color(0xFFFFFFFF),
    container = Color(0xFFECEEF6),
    containerHigh = Color(0xFFDFE3EE),
    outline = Color(0xFFC4C8D3),
    primary = Color(0xFF3456A6),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9E2FF),
    onPrimaryContainer = Color(0xFF0E2A66),
    text = Color(0xFF1A1C22),
    muted = Color(0xFF4A505C),
    thickLine = Color(0xFF3A3F4A),
    thinLine = Color(0xFFCDD2DD),
    given = Color(0xFF1A1C22),
    entered = Color(0xFF3456A6),
    note = Color(0xFF596071),
    selected = Color(0xFFB9CBFF),
    sameDigit = Color(0xFFCFDBFF),
    peer = Color(0xFFE7ECFA),
    error = Color(0xFFB3261E),
    errorBg = Color(0xFFFCE4E2),
    keyBg = Color(0xFFE3E8F7),
    keyText = Color(0xFF3456A6),
    track = Color(0x47808080),
)

val DarkColors = SudokuColors(
    bg = Color(0xFF111318),
    surface = Color(0xFF1A1C22),
    container = Color(0xFF24272F),
    containerHigh = Color(0xFF2E313A),
    outline = Color(0xFF454A56),
    primary = Color(0xFFB1C5FF),
    onPrimary = Color(0xFF0E2A66),
    primaryContainer = Color(0xFF26448C),
    onPrimaryContainer = Color(0xFFD9E2FF),
    text = Color(0xFFE2E2E9),
    muted = Color(0xFFC1C6D3),
    thickLine = Color(0xFF959BA8),
    thinLine = Color(0xFF3A3E49),
    given = Color(0xFFE2E2E9),
    entered = Color(0xFFB1C5FF),
    note = Color(0xFFA9AEBB),
    selected = Color(0xFF34508F),
    sameDigit = Color(0xFF283C6E),
    peer = Color(0xFF252D42),
    error = Color(0xFFFFB4AB),
    errorBg = Color(0xFF5A1D19),
    keyBg = Color(0xFF262C3B),
    keyText = Color(0xFFB1C5FF),
    track = Color(0x47A0A0A0),
)

private fun roboto(weight: Int) = Font(
    R.font.roboto,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

/** Bundled so Samsung's system font (SamsungOne) does not replace it. */
val Roboto = FontFamily(roboto(400), roboto(500), roboto(600), roboto(700))

private val LocalSudokuColors = staticCompositionLocalOf { LightColors }

object SudokuTheme {
    val colors: SudokuColors
        @Composable @ReadOnlyComposable get() = LocalSudokuColors.current

    /** Corner radii from the canvas. */
    val cardRadius = 24.dp
    val keyRadius = 16.dp
    val boardRadius = 16.dp
}

/** Digits are centred on their glyph box, not on the line's ascent/descent. */
val CenteredDigits = TextStyle(
    fontFamily = Roboto,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
)

@Composable
fun SudokuTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val c = if (darkTheme) DarkColors else LightColors
    val base = if (darkTheme) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(
        primary = c.primary,
        onPrimary = c.onPrimary,
        primaryContainer = c.primaryContainer,
        onPrimaryContainer = c.onPrimaryContainer,
        background = c.bg,
        onBackground = c.text,
        surface = c.bg,
        onSurface = c.text,
        onSurfaceVariant = c.muted,
        surfaceContainerLowest = c.surface,
        surfaceContainer = c.container,
        surfaceContainerHigh = c.containerHigh,
        outline = c.outline,
        outlineVariant = c.thinLine,
        error = c.error,
        errorContainer = c.errorBg,
    )
    val t = Typography()
    val typography = Typography(
        displayLarge = t.displayLarge.copy(fontFamily = Roboto),
        displayMedium = t.displayMedium.copy(fontFamily = Roboto),
        displaySmall = t.displaySmall.copy(fontFamily = Roboto),
        headlineLarge = t.headlineLarge.copy(fontFamily = Roboto),
        headlineMedium = t.headlineMedium.copy(fontFamily = Roboto),
        headlineSmall = t.headlineSmall.copy(fontFamily = Roboto),
        titleLarge = t.titleLarge.copy(fontFamily = Roboto),
        titleMedium = t.titleMedium.copy(fontFamily = Roboto),
        titleSmall = t.titleSmall.copy(fontFamily = Roboto),
        bodyLarge = t.bodyLarge.copy(fontFamily = Roboto),
        bodyMedium = t.bodyMedium.copy(fontFamily = Roboto),
        bodySmall = t.bodySmall.copy(fontFamily = Roboto),
        labelLarge = t.labelLarge.copy(fontFamily = Roboto),
        labelMedium = t.labelMedium.copy(fontFamily = Roboto),
        labelSmall = t.labelSmall.copy(fontFamily = Roboto),
    )
    CompositionLocalProvider(LocalSudokuColors provides c) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}
