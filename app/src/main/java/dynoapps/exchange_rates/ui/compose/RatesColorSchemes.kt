package dynoapps.exchange_rates.ui.compose

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/** The brand's amber. It is too light for text on light surfaces, so it is a container colour there. */
private val Amber = Color(0xFFFFB300)

/*
 * The colours are tones of four palettes: amber (primary), blue-grey (secondary and, almost
 * without colour, the surfaces), green (tertiary) and red (error). Every role is set, because
 * Material fills in the ones left out from its own purple theme.
 *
 * The background is also window_background in colors.xml, and the website has a copy of these
 * colours in web/public/style.css: change them together.
 */

internal val LightColors = lightColorScheme(
    primary = Color(0xFF7E5700),
    onPrimary = Color.White,
    primaryContainer = Amber,
    onPrimaryContainer = Color(0xFF281900),
    primaryFixed = Color(0xFFFFDEAC),
    primaryFixedDim = Color(0xFFFFBA38),
    onPrimaryFixed = Color(0xFF281900),
    onPrimaryFixedVariant = Color(0xFF604100),
    inversePrimary = Amber,
    secondary = Color(0xFF4D616C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD0E6F2),
    onSecondaryContainer = Color(0xFF081E27),
    secondaryFixed = Color(0xFFD0E6F2),
    secondaryFixedDim = Color(0xFFB4CAD6),
    onSecondaryFixed = Color(0xFF081E27),
    onSecondaryFixedVariant = Color(0xFF354A53),
    tertiary = Color(0xFF2F6B30),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFB0F3A9),
    onTertiaryContainer = Color(0xFF002204),
    tertiaryFixed = Color(0xFFB0F3A9),
    tertiaryFixedDim = Color(0xFF95D68F),
    onTertiaryFixed = Color(0xFF002204),
    onTertiaryFixedVariant = Color(0xFF14521A),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF8F9FB),
    onBackground = Color(0xFF191C1E),
    surface = Color(0xFFF8F9FB),
    onSurface = Color(0xFF191C1E),
    surfaceVariant = Color(0xFFDCE4E9),
    onSurfaceVariant = Color(0xFF40484C),
    surfaceDim = Color(0xFFD9DADC),
    surfaceBright = Color(0xFFF8F9FB),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF2F4F6),
    surfaceContainer = Color(0xFFEDEEF0),
    surfaceContainerHigh = Color(0xFFE7E8EA),
    surfaceContainerHighest = Color(0xFFE1E2E4),
    inverseSurface = Color(0xFF2E3132),
    inverseOnSurface = Color(0xFFEFF1F3),
    outline = Color(0xFF70787D),
    outlineVariant = Color(0xFFC0C8CD),
)

internal val DarkColors = darkColorScheme(
    primary = Amber,
    onPrimary = Color(0xFF432C00),
    // Amber here too, rather than a dark tone, so the add button looks the same in both themes.
    primaryContainer = Amber,
    onPrimaryContainer = Color(0xFF281900),
    primaryFixed = Color(0xFFFFDEAC),
    primaryFixedDim = Color(0xFFFFBA38),
    onPrimaryFixed = Color(0xFF281900),
    onPrimaryFixedVariant = Color(0xFF604100),
    inversePrimary = Color(0xFF7E5700),
    secondary = Color(0xFFB4CAD6),
    onSecondary = Color(0xFF1F333C),
    secondaryContainer = Color(0xFF354A53),
    onSecondaryContainer = Color(0xFFD0E6F2),
    secondaryFixed = Color(0xFFD0E6F2),
    secondaryFixedDim = Color(0xFFB4CAD6),
    onSecondaryFixed = Color(0xFF081E27),
    onSecondaryFixedVariant = Color(0xFF354A53),
    tertiary = Color(0xFF95D68F),
    onTertiary = Color(0xFF00390A),
    tertiaryContainer = Color(0xFF14521A),
    onTertiaryContainer = Color(0xFFB0F3A9),
    tertiaryFixed = Color(0xFFB0F3A9),
    tertiaryFixedDim = Color(0xFF95D68F),
    onTertiaryFixed = Color(0xFF002204),
    onTertiaryFixedVariant = Color(0xFF14521A),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF111415),
    onBackground = Color(0xFFE1E2E4),
    surface = Color(0xFF111415),
    onSurface = Color(0xFFE1E2E4),
    surfaceVariant = Color(0xFF40484C),
    onSurfaceVariant = Color(0xFFC0C8CD),
    surfaceDim = Color(0xFF111415),
    surfaceBright = Color(0xFF373A3B),
    surfaceContainerLowest = Color(0xFF0C0F10),
    surfaceContainerLow = Color(0xFF191C1E),
    surfaceContainer = Color(0xFF1D2022),
    surfaceContainerHigh = Color(0xFF272A2C),
    surfaceContainerHighest = Color(0xFF323537),
    inverseSurface = Color(0xFFE1E2E4),
    inverseOnSurface = Color(0xFF2E3132),
    outline = Color(0xFF8A9297),
    outlineVariant = Color(0xFF40484C),
)
