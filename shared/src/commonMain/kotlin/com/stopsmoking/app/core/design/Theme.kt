package com.stopsmoking.app.core.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stopsmoking.app.core.i18n.LocalStrings
import com.stopsmoking.app.core.settings.ThemePreference
import com.stopsmoking.shared.resources.Res
import com.stopsmoking.shared.resources.readex_pro
import org.jetbrains.compose.resources.Font

/*
 * The palette is clean air: a deep green ground, and fresh mint for what has been earned.
 */
private val DarkColors = darkColorScheme(
    primary = Color(0xFF6FD8A0),
    onPrimary = Color(0xFF00391F),
    primaryContainer = Color(0xFF14523A),
    onPrimaryContainer = Color(0xFFB5F2CF),
    secondary = Color(0xFFA9CBB9),
    onSecondary = Color(0xFF16352A),
    secondaryContainer = Color(0xFF28483B),
    onSecondaryContainer = Color(0xFFD3EDDF),
    background = Color(0xFF0F1A15),
    onBackground = Color(0xFFEDF5F0),
    surface = Color(0xFF0F1A15),
    onSurface = Color(0xFFEDF5F0),
    surfaceVariant = Color(0xFF22362C),
    onSurfaceVariant = Color(0xFFA8C2B4),
    surfaceContainerLowest = Color(0xFF0A130F),
    surfaceContainerLow = Color(0xFF13211B),
    surfaceContainer = Color(0xFF172720),
    surfaceContainerHigh = Color(0xFF1E3229),
    surfaceContainerHighest = Color(0xFF284034),
    outline = Color(0xFF6E8C7D),
    outlineVariant = Color(0xFF2A4036),
    error = Color(0xFFFF9A8B),
    onError = Color(0xFF4A0D05),
    errorContainer = Color(0xFF6B231A),
    onErrorContainer = Color(0xFFFFDAD4),
    inverseSurface = Color(0xFFDFECE5),
    inverseOnSurface = Color(0xFF172720),
    inversePrimary = Color(0xFF14663F),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF14663F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC9EBD8),
    onPrimaryContainer = Color(0xFF00391F),
    secondary = Color(0xFF3F6353),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFC9EBD8),
    onSecondaryContainer = Color(0xFF00391F),
    background = Color(0xFFF2F7F4),
    onBackground = Color(0xFF13261D),
    surface = Color(0xFFF2F7F4),
    onSurface = Color(0xFF13261D),
    surfaceVariant = Color(0xFFDCE8E1),
    onSurfaceVariant = Color(0xFF455B50),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9FBFA),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFE6EFEA),
    surfaceContainerHighest = Color(0xFFDAE6DF),
    outline = Color(0xFF647A6F),
    outlineVariant = Color(0xFFC8D7CF),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD4),
    onErrorContainer = Color(0xFF410E0B),
    inverseSurface = Color(0xFF1E3229),
    inverseOnSurface = Color(0xFFEDF5F0),
    inversePrimary = Color(0xFF6FD8A0),
)

/** Colours with a fixed meaning that Material has no role for. */
@Immutable
data class SignalColors(
    /** Earned: badges, streak progress, smoke-free days. Readable as text. */
    val fresh: Color,
    /** A cigarette: a muted coral, never an alarm red. */
    val reset: Color,
    /** Days with no information yet. */
    val blank: Color,
)

private val DarkSignals = SignalColors(
    fresh = Color(0xFF6FD8A0),
    reset = Color(0xFFE88782),
    blank = Color(0xFF3B5548),
)

private val LightSignals = SignalColors(
    fresh = Color(0xFF187246),
    reset = Color(0xFFB4443F),
    blank = Color(0xFFB3C8BD),
)

private val LocalSignals = staticCompositionLocalOf { DarkSignals }

val MaterialTheme.signals: SignalColors
    @Composable @ReadOnlyComposable get() = LocalSignals.current

@Composable
private fun readex() = FontFamily(
    listOf(300, 400, 500, 600).map { weight ->
        Font(
            Res.font.readex_pro,
            FontWeight(weight),
            variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
        )
    },
)

/** Arabic letters are joined, so they may be neither spread nor squeezed: [spacing] is false for them. */
private fun typography(family: FontFamily, spacing: Boolean): Typography {
    fun style(size: Int, line: Int, weight: Int, tracking: Double = 0.0) = TextStyle(
        fontFamily = family,
        fontSize = size.sp,
        lineHeight = line.sp,
        fontWeight = FontWeight(weight),
        letterSpacing = if (spacing) tracking.sp else 0.sp,
        // Digits of equal width, so that a running time does not shake.
        fontFeatureSettings = "tnum",
    )
    return Typography(
        displayLarge = style(72, 76, 600, -1.5),
        displayMedium = style(48, 54, 300, -1.2),
        displaySmall = style(32, 40, 600, -0.4),
        headlineLarge = style(28, 36, 500, -0.4),
        headlineMedium = style(24, 32, 500, -0.3),
        headlineSmall = style(20, 28, 500, -0.2),
        titleLarge = style(20, 28, 500, -0.2),
        titleMedium = style(16, 24, 500),
        titleSmall = style(14, 20, 500),
        bodyLarge = style(16, 24, 400),
        bodyMedium = style(14, 21, 400),
        bodySmall = style(12, 18, 400),
        labelLarge = style(14, 20, 500),
        labelMedium = style(12, 16, 500),
        labelSmall = style(11, 16, 500),
    )
}

/** Spread letters for small headings, where the script allows it. */
@Composable
fun TextStyle.spread(by: TextUnit): TextStyle = if (LocalStrings.current.rightToLeft) this else copy(letterSpacing = by)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object Space {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 36.dp
    /** Distance between content and the screen edge. */
    val edge = 20.dp
}

@Composable
fun isDark(theme: ThemePreference): Boolean = when (theme) {
    ThemePreference.DARK -> true
    ThemePreference.LIGHT -> false
    ThemePreference.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun StopSmokingTheme(dark: Boolean = true, content: @Composable () -> Unit) {
    val family = readex()
    val spacing = !LocalStrings.current.rightToLeft
    val type = remember(family, spacing) { typography(family, spacing) }
    CompositionLocalProvider(LocalSignals provides if (dark) DarkSignals else LightSignals) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = type,
            shapes = AppShapes,
            content = content,
        )
    }
}
