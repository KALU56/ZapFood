package com.example.food.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorContrastTest {
    @Test
    fun lightAndDarkThemeRolesMeetWcagContrastThresholds() {
        val schemes = listOf(LightColorScheme, DarkColorScheme)
        schemes.forEach { scheme ->
            assertContrast(scheme.onSurface, scheme.surface, 4.5)
            assertContrast(scheme.onSurfaceVariant, scheme.surface, 4.5)
            assertContrast(scheme.onSurface, scheme.surfaceVariant, 4.5)
            assertContrast(scheme.onSurfaceVariant, scheme.surfaceVariant, 4.5)
            assertContrast(scheme.onPrimary, scheme.primary, 4.5)
            assertContrast(scheme.onSecondary, scheme.secondary, 4.5)
            assertContrast(scheme.onError, scheme.error, 4.5)
            assertContrast(scheme.onPrimaryContainer, scheme.primaryContainer, 4.5)
            assertContrast(scheme.onSecondaryContainer, scheme.secondaryContainer, 4.5)
            assertContrast(scheme.onErrorContainer, scheme.errorContainer, 4.5)
            assertContrast(scheme.primary, scheme.surface, 3.0)
        }
        assertContrast(AppPalette.DarkOnSuccess, AppPalette.DarkSuccess, 4.5)
        assertContrast(AppPalette.LightOnSuccess, AppPalette.LightSuccess, 4.5)
        assertContrast(AppPalette.DarkOnWarning, AppPalette.DarkWarning, 4.5)
        assertContrast(AppPalette.LightOnWarning, AppPalette.LightWarning, 4.5)
    }

    private fun assertContrast(foreground: Color, background: Color, minimum: Double) {
        val foregroundLuminance = foreground.luminance().toDouble()
        val backgroundLuminance = background.luminance().toDouble()
        val lighter = maxOf(foregroundLuminance, backgroundLuminance)
        val darker = minOf(foregroundLuminance, backgroundLuminance)
        val ratio = (lighter + 0.05) / (darker + 0.05)
        assertTrue(
            "Expected contrast >= $minimum but was $ratio for $foreground on $background",
            ratio >= minimum
        )
    }
}
