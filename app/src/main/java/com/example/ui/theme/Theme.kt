package com.example.ui.theme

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
data class FinanceColors(
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val aiAccent: Color,
    val aiAccentSecondary: Color,
    val aiContainer: Color,
    val cardBorder: Color,
    val subtleText: Color,
    val isDark: Boolean
)

private val LightFinanceColors = FinanceColors(
    income = EmeraldPrimary,
    incomeContainer = EmeraldSoftLight,
    expense = CoralExpense,
    expenseContainer = CoralSoftLight,
    warning = AmberWarning,
    warningContainer = AmberSoftLight,
    aiAccent = IndigoAi,
    aiAccentSecondary = VioletAi,
    aiContainer = IndigoSoftLight,
    cardBorder = Slate200,
    subtleText = Slate500,
    isDark = false
)

private val DarkFinanceColors = FinanceColors(
    income = EmeraldBright,
    incomeContainer = EmeraldSoftDark,
    expense = CoralBright,
    expenseContainer = CoralSoftDark,
    warning = AmberBright,
    warningContainer = AmberSoftDark,
    aiAccent = Color(0xFF818CF8),
    aiAccentSecondary = Color(0xFFA78BFA),
    aiContainer = IndigoSoftDark,
    cardBorder = Slate800,
    subtleText = Slate400,
    isDark = true
)

val LocalFinanceColors = staticCompositionLocalOf { LightFinanceColors }

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoftLight,
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = IndigoAi,
    onSecondary = Color.White,
    secondaryContainer = IndigoSoftLight,
    onSecondaryContainer = Color(0xFF312E81),
    tertiary = VioletAi,
    onTertiary = Color.White,
    background = Slate50,
    onBackground = Slate900,
    surface = Color.White,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate600,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Slate50,
    surfaceContainer = Slate100,
    surfaceContainerHigh = Slate200,
    surfaceContainerHighest = Slate300,
    outline = Slate300,
    outlineVariant = Slate200,
    error = CoralExpense,
    onError = Color.White,
    errorContainer = CoralSoftLight,
    onErrorContainer = Color(0xFF881337)
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldBright,
    onPrimary = Color(0xFF022C22),
    primaryContainer = EmeraldSoftDark,
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = Color(0xFF818CF8),
    onSecondary = Color(0xFF1E1B4B),
    secondaryContainer = IndigoSoftDark,
    onSecondaryContainer = Color(0xFFE0E7FF),
    tertiary = Color(0xFFA78BFA),
    onTertiary = Color(0xFF2E1065),
    background = Slate950,
    onBackground = Slate50,
    surface = DarkCard,
    onSurface = Slate50,
    surfaceVariant = DarkCardElevated,
    onSurfaceVariant = Slate300,
    surfaceContainerLowest = Slate950,
    surfaceContainerLow = Color(0xFF0F172A),
    surfaceContainer = DarkCard,
    surfaceContainerHigh = DarkCardElevated,
    surfaceContainerHighest = Slate800,
    outline = Slate700,
    outlineVariant = Slate800,
    error = CoralBright,
    onError = Color(0xFF4C0519),
    errorContainer = CoralSoftDark,
    onErrorContainer = Color(0xFFFECDD3)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TaiChinhAiTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val financeColors = if (darkTheme) DarkFinanceColors else LightFinanceColors

    CompositionLocalProvider(LocalFinanceColors provides financeColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}

object FinanceTheme {
    val colors: FinanceColors
        @Composable get() = LocalFinanceColors.current
}
