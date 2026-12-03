package com.digistudio.exammanta.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class ExamExtendedColors(
    val isDark: Boolean,
    val verified: Color,
    val verifiedContainer: Color,
    val onVerifiedContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val alert: Color,
    val alertContainer: Color,
    val onAlertContainer: Color,
)

private val LightExamExtendedColors = ExamExtendedColors(
    isDark = false,
    verified = VerifiedGreen,
    verifiedContainer = VerifiedGreenContainer,
    onVerifiedContainer = VerifiedGreenOnContainer,
    warning = WarningAmber,
    warningContainer = WarningAmberContainer,
    onWarningContainer = WarningAmberOnContainer,
    alert = AlertRed,
    alertContainer = AlertRedContainer,
    onAlertContainer = AlertRedOnContainer,
)

private val DarkExamExtendedColors = ExamExtendedColors(
    isDark = true,
    verified = DarkVerifiedGreen,
    verifiedContainer = DarkVerifiedGreenContainer,
    onVerifiedContainer = DarkVerifiedGreenOnContainer,
    warning = DarkWarningAmber,
    warningContainer = DarkWarningAmberContainer,
    onWarningContainer = DarkWarningAmberOnContainer,
    alert = DarkAlertRed,
    alertContainer = DarkAlertRedContainer,
    onAlertContainer = DarkAlertRedOnContainer,
)

val LocalExamColors = staticCompositionLocalOf { LightExamExtendedColors }

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = DarkEmeraldOnPrimary,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = DarkEmeraldOnContainer,
    secondary = DarkGoldSecondary,
    onSecondary = DarkGoldOnSecondary,
    secondaryContainer = DarkGoldContainer,
    onSecondaryContainer = DarkGoldOnContainer,
    tertiary = TealContainer,
    onTertiary = TealOnContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = DarkAlertRed,
    onError = AlertRedOnContainer,
    errorContainer = DarkAlertRedContainer,
    onErrorContainer = DarkAlertRedOnContainer,
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = GoldSecondary,
    onSecondary = GoldOnSecondary,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = GoldOnContainer,
    tertiary = TealTertiary,
    onTertiary = TealOnTertiary,
    tertiaryContainer = TealContainer,
    onTertiaryContainer = TealOnContainer,
    background = SlateBackground,
    onBackground = SlateOnBackground,
    surface = SlateSurface,
    onSurface = SlateOnBackground,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = SlateOnSurfaceVariant,
    outline = SlateOutline,
    error = AlertRed,
    onError = Color.White,
    errorContainer = AlertRedContainer,
    onErrorContainer = AlertRedOnContainer,
)

val ExamShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ExamGuardTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExamExtendedColors else LightExamExtendedColors

    CompositionLocalProvider(LocalExamColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = ExamShapes,
            content = content,
        )
    }
}
