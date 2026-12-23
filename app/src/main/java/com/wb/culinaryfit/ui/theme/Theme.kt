package com.wb.culinaryfit.ui.theme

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
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.wb.culinaryfit.R

// Colours from the "Culinary Fit Today screen" design, the chosen "Saffron and ink" scheme
// (HANDOFF.md's token table): ink-blue surfaces with a saffron accent. Light and dark follow the device.
// Each Material slot is noted with the handoff token it carries.

private val Light = lightColorScheme(
    primary = Color(0xFF8A5500), onPrimary = Color(0xFFFFFFFF),                    // accent: active tab, plus signs, links
    primaryContainer = Color(0xFFFFC145), onPrimaryContainer = Color(0xFF241800),  // button, onButton: Log food
    secondaryContainer = Color(0xFFEDF2F9), onSecondaryContainer = Color(0xFF12203A), // plateWell: notices, tab indicator
    tertiary = Color(0xFF0F7F73),                                                  // protein
    background = Color(0xFFE9EFF8), onBackground = Color(0xFF12203A),              // background, text
    surface = Color(0xFFE9EFF8), onSurface = Color(0xFF12203A),
    surfaceVariant = Color(0xFFD5DEEC), onSurfaceVariant = Color(0xFF506079),      // track, textMuted
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF), surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFFFFFFF),                                   // card
    outline = Color(0xFFD5DEEC), outlineVariant = Color(0xFFD5DEEC),               // track
    error = Color(0xFFB3261E), errorContainer = Color(0xFFFBE4E2), onErrorContainer = Color(0xFFB3261E), // overBudget
)

private val Dark = darkColorScheme(
    primary = Color(0xFFFFC145), onPrimary = Color(0xFF241800),                    // accent
    primaryContainer = Color(0xFFFFC145), onPrimaryContainer = Color(0xFF241800),  // button, onButton
    secondaryContainer = Color(0xFF1B2C46), onSecondaryContainer = Color(0xFFF1F5FB), // plateWell
    tertiary = Color(0xFF5FC9B8),                                                  // protein
    background = Color(0xFF0F1B2D), onBackground = Color(0xFFF1F5FB),              // background, text
    surface = Color(0xFF0F1B2D), onSurface = Color(0xFFF1F5FB),
    surfaceVariant = Color(0xFF2B4060), onSurfaceVariant = Color(0xFFA2B3C9),      // track, textMuted
    surfaceContainerLowest = Color(0xFF182840), surfaceContainerLow = Color(0xFF182840),
    surfaceContainer = Color(0xFF182840), surfaceContainerHigh = Color(0xFF182840),
    surfaceContainerHighest = Color(0xFF182840),                                   // card
    outline = Color(0xFF2B4060), outlineVariant = Color(0xFF2F4668),               // track, plateRim
    error = Color(0xFFFF5D4F), errorContainer = Color(0xFF3A2230), onErrorContainer = Color(0xFFFF5D4F), // overBudget
)

/** Handoff tokens with no Material slot. Read them through [AppColors.current]. */
data class AppColors(
    val eaten: Color, val onEaten: Color, val navBar: Color, val protein: Color, val fiber: Color,
    val plateRim: Color, val plateShadow: Color, val plateWell: Color, val plateCenter: Color, val cutlery: Color,
) {
    companion object {
        val current: AppColors
            @Composable @ReadOnlyComposable get() = LocalAppColors.current
    }
}

private val LightApp = AppColors(
    eaten = Color(0xFFC27D00), onEaten = Color(0xFF0F1A30), navBar = Color(0xFFFFFFFF),
    protein = Color(0xFF0F7F73), fiber = Color(0xFF6B4FC4),
    plateRim = Color(0xFFFFFFFF), plateShadow = Color(0xFFBCC9DC), plateWell = Color(0xFFEDF2F9),
    plateCenter = Color(0xFFFFFFFF), cutlery = Color(0xFF8496B0),
)
private val DarkApp = AppColors(
    eaten = Color(0xFFFFC145), onEaten = Color(0xFF241800), navBar = Color(0xFF14233A),
    protein = Color(0xFF5FC9B8), fiber = Color(0xFFB9A5F5),
    plateRim = Color(0xFF2F4668), plateShadow = Color(0xFF091220), plateWell = Color(0xFF1B2C46),
    plateCenter = Color(0xFF0F1B2D), cutlery = Color(0xFF8496B0),
)

private val LocalAppColors = staticCompositionLocalOf { DarkApp }

/** Gabarito, the design's typeface: one variable file, instanced at each weight used. */
@OptIn(ExperimentalTextApi::class)
private val Gabarito = FontFamily(listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map {
    Font(R.font.gabarito, it, variationSettings = FontVariation.Settings(FontVariation.weight(it.weight)))
})

/** Gabarito throughout; headings bold, as in the Today design. */
private val Type = Typography().run {
    fun TextStyle.g(weight: FontWeight? = null) = copy(fontFamily = Gabarito, fontWeight = weight ?: fontWeight)
    copy(
        displayLarge = displayLarge.g(FontWeight.Bold), displayMedium = displayMedium.g(FontWeight.Bold),
        displaySmall = displaySmall.g(FontWeight.Bold),
        headlineLarge = headlineLarge.g(FontWeight.Bold), headlineMedium = headlineMedium.g(FontWeight.Bold),
        headlineSmall = headlineSmall.g(FontWeight.Bold),
        titleLarge = titleLarge.g(FontWeight.Bold), titleMedium = titleMedium.g(FontWeight.SemiBold),
        titleSmall = titleSmall.g(FontWeight.SemiBold),
        bodyLarge = bodyLarge.g(), bodyMedium = bodyMedium.g(), bodySmall = bodySmall.g(),
        labelLarge = labelLarge.g(FontWeight.Medium), labelMedium = labelMedium.g(FontWeight.Medium),
        labelSmall = labelSmall.g(FontWeight.Medium),
    )
}

// Inputs 12, media 14, cards 16 on phones; buttons and chips are pills by default in Material 3.
private val Radii = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(18.dp),
)

@Composable
fun CulinaryFitTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    CompositionLocalProvider(LocalAppColors provides if (dark) DarkApp else LightApp) {
        MaterialTheme(
            colorScheme = if (dark) Dark else Light,
            typography = Type,
            shapes = Radii,
            content = content,
        )
    }
}
