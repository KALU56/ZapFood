package com.example.food.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

internal object AppPalette {
    val DarkBackground = Color(0xFF0D0D0F)
    val DarkSurface = Color(0xFF151518)
    val DarkCard = Color(0xFF1C1C20)
    val DarkPrimary = Color(0xFFFF6B00)
    val DarkPrimaryContainer = Color(0xFF5C2D12)
    val DarkOnPrimaryContainer = Color(0xFFFFE7D6)
    val DarkSecondary = Color(0xFF3185F5)
    val DarkSecondaryContainer = Color(0xFF1E3A5F)
    val DarkOnSecondaryContainer = Color(0xFFDBEAFE)
    val DarkText = Color(0xFFFFFFFF)
    val DarkTextSecondary = Color(0xFFA1A1AA)
    val DarkBorder = Color(0xFF3F3F46)
    val DarkError = Color(0xFFFF6B6B)
    val DarkErrorContainer = Color(0xFF5F2121)
    val DarkOnErrorContainer = Color(0xFFFFDAD6)
    val DarkSuccess = Color(0xFF4ADE80)
    val DarkOnSuccess = DarkBackground
    val DarkWarning = Color(0xFFFBBF24)
    val DarkOnWarning = DarkBackground
    val DarkInverseSurface = Color(0xFFE4E4E7)
    val DarkInverseOnSurface = Color(0xFF18181B)

    val LightBackground = Color(0xFFF7F7F8)
    val LightSurface = Color(0xFFFFFFFF)
    val LightCard = Color(0xFFF1F1F4)
    val LightPrimary = Color(0xFFC2410C)
    val LightPrimaryContainer = Color(0xFFFFE7D6)
    val LightOnPrimaryContainer = Color(0xFF7C2D12)
    val LightSecondary = Color(0xFF2563EB)
    val LightSecondaryContainer = Color(0xFFDBEAFE)
    val LightOnSecondaryContainer = Color(0xFF1E3A8A)
    val LightText = Color(0xFF18181B)
    val LightTextSecondary = Color(0xFF52525B)
    val LightBorder = Color(0xFFD4D4D8)
    val LightError = Color(0xFFB42318)
    val LightErrorContainer = Color(0xFFFEE4E2)
    val LightOnErrorContainer = Color(0xFF7A271A)
    val LightSuccess = Color(0xFF15803D)
    val LightOnSuccess = Color.White
    val LightWarning = Color(0xFFB45309)
    val LightOnWarning = Color.White
    val LightInverseSurface = Color(0xFF27272A)
    val LightInverseOnSurface = Color(0xFFF4F4F5)
    val DarkInfo = Color(0xFF60A5FA)
    val DarkOnInfo = DarkBackground
    val LightInfo = Color(0xFF1D4ED8)
    val LightOnInfo = Color.White
}

object AppColors {
    val Background: Color
        @Composable get() = MaterialTheme.colorScheme.background
    val BackgroundSecondary: Color
        @Composable get() = MaterialTheme.colorScheme.surface
    val Card: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceVariant
    val ElevatedSurface: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceVariant
    val Primary: Color
        @Composable get() = MaterialTheme.colorScheme.primary
    val Secondary: Color
        @Composable get() = MaterialTheme.colorScheme.secondary
    val TextPrimary: Color
        @Composable get() = MaterialTheme.colorScheme.onSurface
    val TextSecondary: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
    val TextMuted: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
    val Border: Color
        @Composable get() = MaterialTheme.colorScheme.outline
    val Disabled: Color
        @Composable get() = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    val Success: Color
        @Composable get() = MaterialTheme.semanticColors.success
    val OnSuccess: Color
        @Composable get() = MaterialTheme.semanticColors.onSuccess
    val Warning: Color
        @Composable get() = MaterialTheme.semanticColors.warning
    val OnWarning: Color
        @Composable get() = MaterialTheme.semanticColors.onWarning
    val Error: Color
        @Composable get() = MaterialTheme.colorScheme.error
    val Information: Color
        @Composable get() = MaterialTheme.semanticColors.info
}

val PrimaryOrange: Color
    @Composable get() = AppColors.Primary
val BackgroundDark: Color
    @Composable get() = AppColors.Background
val SurfaceDark: Color
    @Composable get() = AppColors.BackgroundSecondary
val TextPrimary: Color
    @Composable get() = AppColors.TextPrimary
val TextSecondary: Color
    @Composable get() = AppColors.TextSecondary
val ErrorRed: Color
    @Composable get() = AppColors.Error
val LightErrorRed: Color
    @Composable get() = AppColors.Error
val DividerColor: Color
    @Composable get() = AppColors.Border
val CardBackground: Color
    @Composable get() = AppColors.Card
val SuccessGreen: Color
    @Composable get() = AppColors.Success
val WarningAmber: Color
    @Composable get() = AppColors.Warning
val DarkSuccessGreen: Color
    @Composable get() = AppColors.Success
val DarkWarningAmber: Color
    @Composable get() = AppColors.Warning
