package com.wb.culinaryfit.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wb.culinaryfit.R

// Colours, fonts and radii from the Culinary Code design handoff (culinary-code-ui/src/app/tokens.css),
// so the app reads as part of the same product. Light and dark follow the device.

private val Light = lightColorScheme(
    primary = Color(0xFFC2412D), onPrimary = Color(0xFFFFFFFF),            // accent, on-accent
    primaryContainer = Color(0xFFF1DCCF), onPrimaryContainer = Color(0xFF1E1B16), // band
    secondaryContainer = Color(0xFFFBEAE4), onSecondaryContainer = Color(0xFF1E1B16), // sel: notices, chips
    tertiary = Color(0xFF2F6B43),                                           // ok
    background = Color(0xFFF6F1E7), onBackground = Color(0xFF1E1B16),      // bg, ink
    surface = Color(0xFFF6F1E7), onSurface = Color(0xFF1E1B16),
    surfaceVariant = Color(0xFFEADFCC), onSurfaceVariant = Color(0xFF6B6358), // ph, muted
    surfaceContainerLowest = Color(0xFFFFFDF8), surfaceContainerLow = Color(0xFFFFFDF8),
    surfaceContainer = Color(0xFFFFFDF8), surfaceContainerHigh = Color(0xFFFFFDF8),
    surfaceContainerHighest = Color(0xFFFFFDF8),                            // cards: surface
    outline = Color(0xFFD9CDB8), outlineVariant = Color(0xFFE4DBCB),       // line2, line
    error = Color(0xFFB3261E), errorContainer = Color(0xFFFBEAE4), onErrorContainer = Color(0xFFB3261E),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFE2644D), onPrimary = Color(0xFF1A0F0C),
    primaryContainer = Color(0xFF2A1D18), onPrimaryContainer = Color(0xFFF3EDE3),
    secondaryContainer = Color(0xFF2E1E19), onSecondaryContainer = Color(0xFFF3EDE3),
    tertiary = Color(0xFF8FD6A8),
    background = Color(0xFF171513), onBackground = Color(0xFFF3EDE3),
    surface = Color(0xFF171513), onSurface = Color(0xFFF3EDE3),
    surfaceVariant = Color(0xFF2A2520), onSurfaceVariant = Color(0xFFA89E90),
    surfaceContainerLowest = Color(0xFF211E1A), surfaceContainerLow = Color(0xFF211E1A),
    surfaceContainer = Color(0xFF211E1A), surfaceContainerHigh = Color(0xFF211E1A),
    surfaceContainerHighest = Color(0xFF211E1A),
    outline = Color(0xFF40382F), outlineVariant = Color(0xFF2F2A24),
    error = Color(0xFFF28B82), errorContainer = Color(0xFF2E1E19), onErrorContainer = Color(0xFFF28B82),
)

/** One variable font file per family, instanced at each weight. */
@OptIn(ExperimentalTextApi::class)
private fun family(res: Int) = FontFamily(listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold).map {
    Font(res, it, variationSettings = FontVariation.Settings(FontVariation.weight(it.weight)))
})

/** Abhaya Libre ships as static weights; only Regular is bundled, so headings stay at Normal. */
private val Display = FontFamily(Font(R.font.abhaya_libre, FontWeight.Normal))
private val Ui = family(R.font.lora)

/** Abhaya Libre Regular for headings (display, headline, title large), Lora for everything else. */
private val Type = Typography().run {
    copy(
        displayLarge = displayLarge.copy(fontFamily = Display), displayMedium = displayMedium.copy(fontFamily = Display),
        displaySmall = displaySmall.copy(fontFamily = Display),
        headlineLarge = headlineLarge.copy(fontFamily = Display, fontWeight = FontWeight.Normal),
        headlineMedium = headlineMedium.copy(fontFamily = Display, fontWeight = FontWeight.Normal),
        headlineSmall = headlineSmall.copy(fontFamily = Display, fontWeight = FontWeight.Normal),
        titleLarge = titleLarge.copy(fontFamily = Display, fontWeight = FontWeight.Normal),
        titleMedium = titleMedium.copy(fontFamily = Ui, fontWeight = FontWeight.SemiBold),
        titleSmall = titleSmall.copy(fontFamily = Ui, fontWeight = FontWeight.SemiBold),
        bodyLarge = bodyLarge.copy(fontFamily = Ui), bodyMedium = bodyMedium.copy(fontFamily = Ui),
        bodySmall = bodySmall.copy(fontFamily = Ui),
        labelLarge = labelLarge.copy(fontFamily = Ui), labelMedium = labelMedium.copy(fontFamily = Ui),
        labelSmall = labelSmall.copy(fontFamily = Ui),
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
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        typography = Type,
        shapes = Radii,
        content = content,
    )
}
