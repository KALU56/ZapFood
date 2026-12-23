package com.example.food.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

object AppSpacing {
    val xxSmall = 4.dp
    val xSmall = 8.dp
    val small = 8.dp
    val mediumCompact = 12.dp
    val mediumSmall = 16.dp
    val medium = 16.dp
    val mediumLarge = 24.dp
    val large = 24.dp
    val xLarge = 32.dp
}

object AppShapes {
    val small = RoundedCornerShape(12.dp)
    val medium = RoundedCornerShape(16.dp)
    val large = RoundedCornerShape(24.dp)
}

private val AppMaterialShapes = Shapes(
    extraSmall = AppShapes.small,
    small = AppShapes.small,
    medium = AppShapes.medium,
    large = AppShapes.large,
    extraLarge = AppShapes.large
)

internal val DarkColorScheme = darkColorScheme(
    primary = AppPalette.DarkPrimary,
    onPrimary = AppPalette.DarkBackground,
    primaryContainer = AppPalette.DarkPrimaryContainer,
    onPrimaryContainer = AppPalette.DarkOnPrimaryContainer,
    secondary = AppPalette.DarkSecondary,
    onSecondary = AppPalette.DarkBackground,
    secondaryContainer = AppPalette.DarkSecondaryContainer,
    onSecondaryContainer = AppPalette.DarkOnSecondaryContainer,
    tertiary = AppPalette.DarkSecondary,
    onTertiary = AppPalette.DarkBackground,
    background = AppPalette.DarkBackground,
    onBackground = AppPalette.DarkText,
    surface = AppPalette.DarkSurface,
    onSurface = AppPalette.DarkText,
    surfaceVariant = AppPalette.DarkCard,
    onSurfaceVariant = AppPalette.DarkTextSecondary,
    error = AppPalette.DarkError,
    onError = AppPalette.DarkBackground,
    errorContainer = AppPalette.DarkErrorContainer,
    onErrorContainer = AppPalette.DarkOnErrorContainer,
    outline = AppPalette.DarkBorder,
    outlineVariant = AppPalette.DarkBorder,
    inverseSurface = AppPalette.DarkInverseSurface,
    inverseOnSurface = AppPalette.DarkInverseOnSurface,
    inversePrimary = AppPalette.LightPrimary
)

internal val LightColorScheme = lightColorScheme(
    primary = AppPalette.LightPrimary,
    onPrimary = Color.White,
    primaryContainer = AppPalette.LightPrimaryContainer,
    onPrimaryContainer = AppPalette.LightOnPrimaryContainer,
    secondary = AppPalette.LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = AppPalette.LightSecondaryContainer,
    onSecondaryContainer = AppPalette.LightOnSecondaryContainer,
    tertiary = AppPalette.LightSecondary,
    onTertiary = Color.White,
    background = AppPalette.LightBackground,
    onBackground = AppPalette.LightText,
    surface = AppPalette.LightSurface,
    onSurface = AppPalette.LightText,
    surfaceVariant = AppPalette.LightCard,
    onSurfaceVariant = AppPalette.LightTextSecondary,
    error = AppPalette.LightError,
    onError = Color.White,
    errorContainer = AppPalette.LightErrorContainer,
    onErrorContainer = AppPalette.LightOnErrorContainer,
    outline = AppPalette.LightBorder,
    outlineVariant = Color(0xFFE4E4E7),
    inverseSurface = AppPalette.LightInverseSurface,
    inverseOnSurface = AppPalette.LightInverseOnSurface,
    inversePrimary = AppPalette.DarkPrimary
)

data class SemanticColors(
    val success: Color,
    val onSuccess: Color,
    val warning: Color,
    val onWarning: Color,
    val info: Color,
    val onInfo: Color
)

val LocalSemanticColors = staticCompositionLocalOf {
    SemanticColors(
        AppPalette.DarkSuccess,
        AppPalette.DarkOnSuccess,
        AppPalette.DarkWarning,
        AppPalette.DarkOnWarning,
        AppPalette.DarkInfo,
        AppPalette.DarkOnInfo
    )
}

val MaterialTheme.semanticColors: SemanticColors
    @Composable get() = LocalSemanticColors.current

@Composable
fun FoodTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) {
        SemanticColors(
            AppPalette.DarkSuccess,
            AppPalette.DarkOnSuccess,
            AppPalette.DarkWarning,
            AppPalette.DarkOnWarning,
            AppPalette.DarkInfo,
            AppPalette.DarkOnInfo
        )
    } else {
        SemanticColors(
            AppPalette.LightSuccess,
            AppPalette.LightOnSuccess,
            AppPalette.LightWarning,
            AppPalette.LightOnWarning,
            AppPalette.LightInfo,
            AppPalette.LightOnInfo
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(
        LocalSemanticColors provides semanticColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = AppMaterialShapes,
            typography = Typography,
            content = content
        )
    }
}